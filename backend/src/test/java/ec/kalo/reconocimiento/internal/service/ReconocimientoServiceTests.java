package ec.kalo.reconocimiento.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.kalo.reconocimiento.internal.motor.FalloDelMotor;
import ec.kalo.reconocimiento.internal.motor.GeminiReconocedor;
import ec.kalo.reconocimiento.internal.motor.PlatoIa;
import ec.kalo.reconocimiento.internal.motor.Reconocedor;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import com.sun.net.httpserver.HttpServer;
import ec.kalo.compartido.DatosInvalidosException;
import ec.kalo.compartido.ServicioExternoNoDisponibleException;
import ec.kalo.reconocimiento.internal.motor.PlatoIa.AlimentoIa;
import ec.kalo.reconocimiento.internal.motor.PlatoIa.PuntoIa;
import ec.kalo.reconocimiento.ReconocimientoDtos.Punto;
import ec.kalo.reconocimiento.ReconocimientoDtos.Reconocimiento;
import org.junit.jupiter.api.Test;

/**
 * Prueba cómo se elige el motor y cómo se revisa lo que responde, con motores falsos. Los límites son cortos
 * (300 ms para Gemini y 600 ms para Apple) para que los tests sean rápidos; en producción son 3 s y 4 s.
 */
class ReconocimientoServiceTests {

	private static final byte[] FOTO = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0 };
	private static final Duration LIMITE_GEMINI = Duration.ofMillis(300);
	private static final Duration LIMITE_APPLE = Duration.ofMillis(600);
	private static final AlimentoIa PESCADO = new AlimentoIa("Pescado", 180.0, 210.0, 38.0, 0.0, 5.5,
			new PuntoIa(0.72, 0.45));
	private static final AlimentoIa ARROZ = new AlimentoIa(" Arroz ", 150.4, 195.0, 4.04, 42.0, 0.44, null);

	@Test
	void usaGeminiSiRespondeATiempoYCalculaLosTotales() {
		var servicio = servicio(responde(0, plato(PESCADO, ARROZ)), responde(0, plato(ARROZ)));

		Reconocimiento resultado = servicio.reconocer(FOTO);

		assertThat(resultado.fuente()).isEqualTo("gemini");
		assertThat(resultado.alimentos()).hasSize(2);
		assertThat(resultado.alimentos().getFirst().punto()).isEqualTo(new Punto(0.72, 0.45));
		assertThat(resultado.alimentos().get(1).nombre()).isEqualTo("Arroz");
		assertThat(resultado.alimentos().get(1).gramos()).isEqualTo(150);
		assertThat(resultado.kcal()).isEqualTo(405);
		assertThat(resultado.proteinas()).isEqualTo(42.0);
		assertThat(resultado.carbohidratos()).isEqualTo(42.0);
		assertThat(resultado.grasas()).isEqualTo(5.9);
		assertThat(resultado.puntajeSalud()).isEqualTo(8);
	}

	@Test
	void alElegirGeminiCancelaApple() {
		var appleEnCurso = new CompletableFuture<PlatoIa>();
		var servicio = servicio(responde(0, plato(ARROZ)), new MotorFalso("", true, () -> appleEnCurso));

		assertThat(servicio.reconocer(FOTO).fuente()).isEqualTo("gemini");
		assertThat(appleEnCurso).isCancelled();
	}

	@Test
	void conLosLimitesDeProduccionGeminiTieneHasta3ComaCincoSegundos() {
		var servicio = new ReconocimientoServiceImpl(responde(3200, plato(PESCADO)).llamado("gemini"),
				responde(0, plato(ARROZ)).llamado("apple"), Duration.parse(ReconocimientoServiceImpl.LIMITE_GEMINI),
				Duration.parse(ReconocimientoServiceImpl.LIMITE_APPLE));

		assertThat(servicio.reconocer(FOTO).fuente()).isEqualTo("gemini");
	}

	@Test
	void siGeminiFallaUsaApple() {
		var servicio = servicio(falla(new FalloDelMotor("Gemini respondió 503")), responde(100, plato(ARROZ)));

		assertThat(servicio.reconocer(FOTO).fuente()).isEqualTo("apple");
	}

	@Test
	void siGeminiSePasaDelLimiteUsaApple() {
		var servicio = servicio(responde(1000, plato(PESCADO)), responde(400, plato(ARROZ)));
		long inicio = System.nanoTime();

		assertThat(servicio.reconocer(FOTO).fuente()).isEqualTo("apple");
		assertThat(Duration.ofNanos(System.nanoTime() - inicio)).isLessThan(LIMITE_APPLE.plusMillis(200));
	}

	@Test
	void sinClaveDeGeminiUsaSoloApple() {
		var servicio = servicio(noDisponible(), responde(0, plato(ARROZ)));

		assertThat(servicio.reconocer(FOTO).fuente()).isEqualTo("apple");
	}

	/** De punta a punta con el motor de Gemini real contra un servidor falso donde los dos modelos fallan. */
	@Test
	void siFallanLosDosModelosDeGeminiUsaApple() throws IOException {
		HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		servidor.createContext("/", intercambio -> {
			intercambio.sendResponseHeaders(503, -1);
			intercambio.close();
		});
		servidor.start();
		try {
			var gemini = new GeminiReconocedor("clave-de-prueba",
					"http://127.0.0.1:" + servidor.getAddress().getPort() + "/v1beta/models/",
					List.of("modelo-a", "modelo-b"));
			var servicio = new ReconocimientoServiceImpl(gemini, responde(100, plato(ARROZ)).llamado("apple"),
					LIMITE_GEMINI, LIMITE_APPLE);

			assertThat(servicio.reconocer(FOTO).fuente()).isEqualTo("apple");
		}
		finally {
			servidor.stop(0);
		}
	}

	@Test
	void siFallanLosDosResponde503() {
		var servicio = servicio(falla(new FalloDelMotor("Gemini respondió 503")), responde(2000, plato(ARROZ)));

		assertThatThrownBy(() -> servicio.reconocer(FOTO)).isInstanceOf(ServicioExternoNoDisponibleException.class)
			.hasMessage("No se pudo reconocer la comida ahora. Intenta otra vez.");
	}

	@Test
	void descartaLosAlimentosFueraDeRango() {
		var malos = List.of(
				new AlimentoIa("Sin gramos", null, 100.0, 1.0, 1.0, 1.0, null),
				new AlimentoIa("Medio gramo", 0.5, 1.0, 0.0, 0.0, 0.0, null),
				new AlimentoIa("Demasiado", 2001.0, 100.0, 1.0, 1.0, 1.0, null),
				new AlimentoIa("Muchas kcal", 100.0, 5001.0, 1.0, 1.0, 1.0, null),
				new AlimentoIa("Proteína negativa", 100.0, 100.0, -1.0, 1.0, 1.0, null),
				new AlimentoIa("  ", 100.0, 100.0, 1.0, 1.0, 1.0, null),
				new AlimentoIa("x".repeat(101), 100.0, 100.0, 1.0, 1.0, 1.0, null),
				new AlimentoIa("Fuera de la foto", 100.0, 100.0, 1.0, 1.0, 1.0, new PuntoIa(1.2, 0.5)),
				new AlimentoIa("Infinito", 100.0, Double.POSITIVE_INFINITY, 1.0, 1.0, 1.0, null));
		var mezcla = new java.util.ArrayList<>(malos);
		mezcla.add(PESCADO);
		var servicio = servicio(responde(0, new PlatoIa(" ", mezcla, 11)), noDisponible());

		Reconocimiento resultado = servicio.reconocer(FOTO);

		assertThat(resultado.alimentos()).extracting(a -> a.nombre()).containsExactly("Pescado");
		assertThat(resultado.kcal()).isEqualTo(210);
		assertThat(resultado.plato()).as("sin nombre válido, el del primer alimento").isEqualTo("Pescado");
		assertThat(resultado.puntajeSalud()).as("fuera de 1 a 10").isNull();
	}

	@Test
	void comoMaximoQuinceAlimentos() {
		var veinte = java.util.Collections.nCopies(20, ARROZ);
		var servicio = servicio(responde(0, new PlatoIa("Arroz", veinte, 5)), noDisponible());

		assertThat(servicio.reconocer(FOTO).alimentos()).hasSize(15);
	}

	@Test
	void sinAlimentosValidosResponde422AunqueAppleInventeAlgo() {
		var servicio = servicio(responde(0, new PlatoIa("Mesa", List.of(), 5)), responde(0, plato(ARROZ)));

		assertThatThrownBy(() -> servicio.reconocer(FOTO)).isInstanceOf(ComidaNoReconocidaException.class)
			.hasMessage("No se reconoció comida en la foto.");
	}

	@Test
	void rechazaLoQueNoEsJpegOEsMuyGrande() {
		var servicio = servicio(responde(0, plato(ARROZ)), responde(0, plato(ARROZ)));
		byte[] grande = new byte[ReglasReconocimiento.BYTES_MAXIMOS_FOTO + 1];
		grande[0] = (byte) 0xFF;
		grande[1] = (byte) 0xD8;
		grande[2] = (byte) 0xFF;

		assertThatThrownBy(() -> servicio.reconocer("%PDF-1.7".getBytes())).isInstanceOf(DatosInvalidosException.class)
			.hasMessage("La foto debe ser un JPEG.");
		assertThatThrownBy(() -> servicio.reconocer(grande)).isInstanceOf(DatosInvalidosException.class)
			.hasMessage("La foto debe pesar 2 MB o menos.");
	}

	// ---------- motores falsos ----------

	/** El primero hace de Gemini y el segundo de Apple: el servicio los recibe con su nombre. */
	private static ReconocimientoService servicio(MotorFalso gemini, MotorFalso apple) {
		return new ReconocimientoServiceImpl(gemini.llamado("gemini"), apple.llamado("apple"), LIMITE_GEMINI, LIMITE_APPLE);
	}

	private static PlatoIa plato(AlimentoIa... alimentos) {
		return new PlatoIa("Pescado con arroz", List.of(alimentos), 8);
	}

	private static MotorFalso responde(long milisegundos, PlatoIa plato) {
		Executor conRetraso = CompletableFuture.delayedExecutor(milisegundos, TimeUnit.MILLISECONDS);
		return new MotorFalso("", true, () -> CompletableFuture.supplyAsync(() -> plato, conRetraso));
	}

	private static MotorFalso falla(RuntimeException error) {
		return new MotorFalso("", true, () -> CompletableFuture.failedFuture(error));
	}

	private static MotorFalso noDisponible() {
		return new MotorFalso("", false, () -> {
			throw new AssertionError("No debe llamarse a un motor que no está disponible");
		});
	}

	private record MotorFalso(String fuente, boolean disponible, Supplier<CompletableFuture<PlatoIa>> resultado)
			implements Reconocedor {

		MotorFalso llamado(String nombre) {
			return new MotorFalso(nombre, disponible, resultado);
		}

		@Override
		public CompletableFuture<PlatoIa> reconocer(byte[] foto, Duration limite) {
			return resultado.get();
		}
	}
}
