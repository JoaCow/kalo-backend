package ec.kalo.reconocimiento.internal.motor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Prueba el motor de Gemini contra un servidor falso en esta Mac: nunca llama a internet. */
class GeminiReconocedorTests {

	private static final String CLAVE = "clave-de-prueba";
	private static final String MODELO = "modelo-prueba";
	private static final byte[] FOTO = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3 };
	private static final Duration LIMITE = Duration.ofSeconds(2);

	private HttpServer servidor;
	private final AtomicReference<HttpExchange> recibida = new AtomicReference<>();
	private final AtomicReference<String> cuerpoRecibido = new AtomicReference<>();
	private volatile int estado;
	private volatile String respuesta;
	/** Respuestas para las primeras peticiones, en orden; después se usa {@code estado} y {@code respuesta}. */
	private final Deque<Respuesta> primeras = new ConcurrentLinkedDeque<>();
	private final AtomicInteger peticiones = new AtomicInteger();
	/** Para las carreras: una respuesta fija por modelo, que gana sobre todo lo anterior. */
	private final Map<String, Respuesta> porModelo = new ConcurrentHashMap<>();

	/** {@code estado} -1 corta la conexión sin responder, como un error de red. */
	private record Respuesta(int estado, String cuerpo, long retrasoMs) {
	}

	@BeforeEach
	void arrancarServidorFalso() throws IOException {
		servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		servidor.createContext("/", intercambio -> {
			peticiones.incrementAndGet();
			recibida.set(intercambio);
			cuerpoRecibido.set(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			String ruta = intercambio.getRequestURI().getPath();
			Respuesta siguiente = porModelo.get(ruta.substring(ruta.lastIndexOf('/') + 1, ruta.indexOf(':')));
			if (siguiente == null) {
				siguiente = primeras.poll();
			}
			if (siguiente == null) {
				siguiente = new Respuesta(estado, respuesta, 0);
			}
			esperar(siguiente.retrasoMs());
			if (siguiente.estado() < 0) {
				intercambio.close();
				return;
			}
			byte[] bytes = siguiente.cuerpo().getBytes(StandardCharsets.UTF_8);
			intercambio.sendResponseHeaders(siguiente.estado(), bytes.length);
			intercambio.getResponseBody().write(bytes);
			intercambio.close();
		});
		// Un hilo por petición: los modelos se consultan a la vez, como en Google.
		servidor.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
		servidor.start();
	}

	@AfterEach
	void apagarServidorFalso() {
		servidor.stop(0);
	}

	@Test
	void leeUnaRespuestaValidaYPasaLosPuntosDe1000A1() {
		responder(200, gemini("""
				{"plato": "Pescado con arroz", "puntajeSalud": 8, "alimentos": [
				  {"nombre": "Pescado", "gramos": 180, "kcal": 210, "proteinas": 38, "carbohidratos": 0,
				   "grasas": 5.5, "punto": {"x": 720, "y": 450}}]}"""));

		PlatoIa plato = motor().reconocer(FOTO, LIMITE).join();

		assertThat(plato.plato()).isEqualTo("Pescado con arroz");
		assertThat(plato.alimentos().getFirst().punto()).isEqualTo(new PlatoIa.PuntoIa(0.72, 0.45));
	}

	@Test
	void mandaLaClaveEnLaCabeceraYLaFotoEnElCuerpo() {
		responder(200, gemini("{\"plato\": \"x\", \"alimentos\": []}"));

		motor().reconocer(FOTO, LIMITE).join();

		assertThat(recibida.get().getRequestHeaders().getFirst("x-goog-api-key")).isEqualTo(CLAVE);
		assertThat(recibida.get().getRequestURI().getPath()).isEqualTo("/v1beta/models/modelo-prueba:generateContent");
		assertThat(recibida.get().getRequestURI().toString()).doesNotContain(CLAVE);
		JsonNode cuerpo = JsonMapper.shared().readTree(cuerpoRecibido.get());
		assertThat(cuerpo.at("/contents/0/parts/1/inlineData/mimeType").asString()).isEqualTo("image/jpeg");
		assertThat(cuerpo.at("/contents/0/parts/1/inlineData/data").asString()).isEqualTo("/9j/AQID");
		assertThat(cuerpo.at("/generationConfig/responseMimeType").asString()).isEqualTo("application/json");
		assertThat(cuerpo.at("/generationConfig/thinkingConfig/thinkingLevel").asString()).isEqualTo("minimal");
		assertThat(cuerpo.at("/generationConfig/responseSchema/properties/alimentos/items/required").toString())
			.contains("punto");
	}

	@Test
	void unErrorDeGeminiFallaSinMostrarLaRespuesta() {
		responder(503, "{\"error\": {\"message\": \"high demand\"}}");

		assertThatThrownBy(() -> motor().reconocer(FOTO, LIMITE).join())
			.isInstanceOf(CompletionException.class)
			.cause()
			.isInstanceOf(FalloDelMotor.class)
			.hasMessage("modelo-prueba respondió 503");
	}

	@Test
	void unFalloPasajeroRapidoSeReintentaUnaVez() {
		primeras.add(new Respuesta(503, "{\"error\": \"high demand\"}", 0));
		responder(200, gemini("{\"plato\": \"Arroz\", \"alimentos\": []}"));

		assertThat(motor().reconocer(FOTO, LIMITE).join().plato()).isEqualTo("Arroz");
		assertThat(peticiones).hasValue(2);
	}

	@Test
	void soloSeReintentaUnaVez() {
		primeras.add(new Respuesta(503, "{\"error\": \"high demand\"}", 0));
		primeras.add(new Respuesta(-1, "", 0));
		responder(200, gemini("{\"plato\": \"Arroz\", \"alimentos\": []}"));

		assertThatThrownBy(() -> motor().reconocer(FOTO, LIMITE).join()).isInstanceOf(CompletionException.class);
		assertThat(peticiones).as("un 503 y luego un error de red: no hay tercer intento").hasValue(2);
	}

	@Test
	void unErrorDeRedRapidoTambienSeReintenta() {
		primeras.add(new Respuesta(-1, "", 0));
		responder(200, gemini("{\"plato\": \"Arroz\", \"alimentos\": []}"));

		assertThat(motor().reconocer(FOTO, LIMITE).join().plato()).isEqualTo("Arroz");
		assertThat(peticiones).hasValue(2);
	}

	@Test
	void noReintentaLoQueNoEsPasajeroNiLoQueFallaTarde() {
		responder(400, "{\"error\": \"clave inválida\"}");
		assertThatThrownBy(() -> motor().reconocer(FOTO, LIMITE).join()).cause().hasMessage("modelo-prueba respondió 400");
		assertThat(peticiones).hasValue(1);

		peticiones.set(0);
		primeras.add(new Respuesta(503, "{}", GeminiReconocedor.REINTENTAR_SI_FALLA_ANTES_DE.toMillis() + 100));
		responder(200, gemini("{\"plato\": \"Arroz\", \"alimentos\": []}"));
		assertThatThrownBy(() -> motor().reconocer(FOTO, Duration.ofSeconds(3)).join()).cause()
			.hasMessage("modelo-prueba respondió 503");
		assertThat(peticiones).as("falló después de 1,5 s").hasValue(1);
	}

	@Test
	void ganaElPrimerModeloQueRespondeBienSinEsperarAlOtro() {
		porModelo.put("rapido", new Respuesta(200, gemini("{\"plato\": \"Rápido\", \"alimentos\": []}"), 0));
		porModelo.put("lento", new Respuesta(200, gemini("{\"plato\": \"Lento\", \"alimentos\": []}"), 1500));
		long inicio = System.nanoTime();

		PlatoIa plato = carrera("lento", "rapido").reconocer(FOTO, LIMITE).join();

		assertThat(plato.plato()).isEqualTo("Rápido");
		assertThat(Duration.ofNanos(System.nanoTime() - inicio)).isLessThan(Duration.ofMillis(1000));
	}

	@Test
	void siUnModeloFallaSirveElOtro() {
		porModelo.put("roto", new Respuesta(400, "{}", 0));
		porModelo.put("sano", new Respuesta(200, gemini("{\"plato\": \"Sano\", \"alimentos\": []}"), 50));

		assertThat(carrera("roto", "sano").reconocer(FOTO, LIMITE).join().plato()).isEqualTo("Sano");
	}

	@Test
	void siFallanLosDosModelosFallaGemini() {
		porModelo.put("uno", new Respuesta(400, "{}", 0));
		porModelo.put("dos", new Respuesta(400, "{}", 30));

		assertThatThrownBy(() -> carrera("uno", "dos").reconocer(FOTO, LIMITE).join()).cause()
			.isInstanceOf(FalloDelMotor.class)
			.hasMessageEndingWith("respondió 400");
	}

	@Test
	void rechazaUnaListaDeModelosVaciaOConCaracteresRaros() {
		assertThatThrownBy(() -> new GeminiReconocedor(CLAVE, urlBase(), List.of(" "))).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> new GeminiReconocedor(CLAVE, urlBase(), List.of("modelo?clave=x")))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void unJsonInvalidoFalla() {
		for (String malo : new String[] { "esto no es JSON", "{\"candidates\": []}", gemini("no es JSON"),
				gemini("null") }) {
			responder(200, malo);

			assertThatThrownBy(() -> motor().reconocer(FOTO, LIMITE).join()).as(malo)
				.cause()
				.isInstanceOf(FalloDelMotor.class);
		}
	}

	@Test
	void sinClaveNoEstaDisponible() {
		assertThat(new GeminiReconocedor(" ", urlBase(), List.of(MODELO)).disponible()).isFalse();
		assertThat(motor().disponible()).isTrue();
	}

	private static void esperar(long milisegundos) {
		try {
			Thread.sleep(milisegundos);
		}
		catch (InterruptedException interrumpido) {
			Thread.currentThread().interrupt();
		}
	}

	private GeminiReconocedor motor() {
		return new GeminiReconocedor(CLAVE, urlBase(), List.of(MODELO));
	}

	private GeminiReconocedor carrera(String... modelos) {
		return new GeminiReconocedor(CLAVE, urlBase(), List.of(modelos));
	}

	private String urlBase() {
		return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/v1beta/models/";
	}

	private void responder(int estado, String respuesta) {
		this.estado = estado;
		this.respuesta = respuesta;
	}

	/** Envuelve el JSON del plato como lo hace la API de Gemini: dentro del texto de la primera respuesta. */
	private static String gemini(String plato) {
		String texto = JsonMapper.shared().writeValueAsString(plato);
		return "{\"candidates\": [{\"content\": {\"parts\": [{\"text\": " + texto + "}], \"role\": \"model\"}}], "
				+ "\"usageMetadata\": {\"totalTokenCount\": 1}}";
	}
}
