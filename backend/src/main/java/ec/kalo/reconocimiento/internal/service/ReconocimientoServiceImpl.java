package ec.kalo.reconocimiento.internal.service;

import java.time.Duration;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import ec.kalo.compartido.ServicioExternoNoDisponibleException;
import ec.kalo.reconocimiento.ReconocimientoApi;
import ec.kalo.reconocimiento.ReconocimientoDtos.Reconocimiento;
import ec.kalo.reconocimiento.internal.motor.FalloDelMotor;
import ec.kalo.reconocimiento.internal.motor.PlatoIa;
import ec.kalo.reconocimiento.internal.motor.Reconocedor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Lanza los dos motores a la vez. Usa Gemini si responde bien dentro de su límite (3,5 s); si no, usa Apple si
 * responde dentro del suyo (4 s, contados desde el mismo inicio). Si el motor elegido no encontró comida, 422:
 * Apple no reemplaza a un Gemini que respondió, porque inventa alimentos en fotos sin comida. Registra cuánto
 * tardó cada motor, nunca la foto ni lo que respondió.
 */
@Service
class ReconocimientoServiceImpl implements ReconocimientoService, ReconocimientoApi {

	/** Límites por defecto, en formato ISO-8601. La app espera 4 s, así que los dos quedan dentro. */
	public static final String LIMITE_GEMINI = "PT3.5S";
	public static final String LIMITE_APPLE = "PT4S";

	private static final Logger log = LoggerFactory.getLogger(ReconocimientoServiceImpl.class);

	private final Reconocedor gemini;
	private final Reconocedor apple;
	private final Duration limiteGemini;
	private final Duration limiteApple;

	ReconocimientoServiceImpl(@Qualifier("geminiReconocedor") Reconocedor gemini,
			@Qualifier("appleReconocedor") Reconocedor apple,
			@Value("${kalo.reconocimiento.limite-gemini:" + LIMITE_GEMINI + "}") Duration limiteGemini,
			@Value("${kalo.reconocimiento.limite-apple:" + LIMITE_APPLE + "}") Duration limiteApple) {
		this.gemini = gemini;
		this.apple = apple;
		this.limiteGemini = limiteGemini;
		this.limiteApple = limiteApple;
	}

	@Override
	public Reconocimiento reconocer(byte[] foto) {
		ReglasReconocimiento.validarFoto(foto);
		long inicio = System.nanoTime();
		CompletableFuture<PlatoIa> geminiEnCurso = lanzar(gemini, foto, limiteGemini);
		CompletableFuture<PlatoIa> appleEnCurso = lanzar(apple, foto, limiteApple);
		CompletableFuture<Reconocimiento> deGemini = revisar(gemini, geminiEnCurso, inicio);
		CompletableFuture<Reconocimiento> deApple = revisar(apple, appleEnCurso, inicio);

		Reconocimiento elegido;
		try {
			elegido = esperar(deGemini, inicio, limiteGemini);
			if (elegido == null) {
				elegido = esperar(deApple, inicio, limiteApple);
			}
		}
		finally {
			// Con un resultado elegido (o sin tiempo), el otro motor ya no sirve: Apple deja de gastar CPU y batería.
			geminiEnCurso.cancel(true);
			appleEnCurso.cancel(true);
		}
		if (elegido == null) {
			throw new ServicioExternoNoDisponibleException(NO_SE_PUDO,
					new FalloDelMotor("Ningún motor respondió a tiempo (el log de cada uno dice por qué)"));
		}
		if (!elegido.tieneAlimentos()) {
			throw new ComidaNoReconocidaException();
		}
		return elegido;
	}

	private static CompletableFuture<PlatoIa> lanzar(Reconocedor motor, byte[] foto, Duration limite) {
		if (!motor.disponible()) {
			return CompletableFuture.failedFuture(new FalloDelMotor(motor.fuente() + " no está disponible"));
		}
		return motor.reconocer(foto, limite);
	}

	private static CompletableFuture<Reconocimiento> revisar(Reconocedor motor, CompletableFuture<PlatoIa> enCurso,
			long inicio) {
		CompletableFuture<Reconocimiento> revisado = enCurso
			.thenApply(plato -> ReglasReconocimiento.revisar(plato, motor.fuente()));
		if (!motor.disponible()) {
			return revisado; // ya se avisó una vez al arrancar; no se repite en cada foto
		}
		return revisado.whenComplete((resultado, error) -> log.info("Reconocimiento con {}: {} ms, {}", motor.fuente(),
				TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio), resumen(resultado, error)));
	}

	/** Espera hasta {@code inicio + limite}; {@code null} si el motor falló o no alcanzó. */
	private static Reconocimiento esperar(CompletableFuture<Reconocimiento> resultado, long inicio, Duration limite) {
		long restante = limite.toNanos() - (System.nanoTime() - inicio);
		try {
			return resultado.get(Math.max(restante, 0), TimeUnit.NANOSECONDS);
		}
		catch (ExecutionException | TimeoutException sinRespuesta) {
			return null;
		}
		catch (InterruptedException interrumpido) {
			Thread.currentThread().interrupt();
			return null;
		}
	}

	/** Solo el tipo de resultado: el motivo de un {@link FalloDelMotor} es nuestro y no lleva datos de la foto. */
	private static String resumen(Reconocimiento resultado, Throwable error) {
		if (error == null) {
			return resultado.tieneAlimentos() ? "alimentos: " + resultado.alimentos().size() : "sin comida";
		}
		Throwable causa = error.getCause() != null ? error.getCause() : error;
		if (causa instanceof CancellationException) {
			return "cancelado porque ya se eligió una respuesta";
		}
		return "falló: " + (causa instanceof FalloDelMotor fallo ? fallo.getMessage() : causa.getClass().getSimpleName());
	}
}
