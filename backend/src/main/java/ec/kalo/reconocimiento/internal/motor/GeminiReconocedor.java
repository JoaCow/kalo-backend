package ec.kalo.reconocimiento.internal.motor;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import ec.kalo.reconocimiento.internal.motor.PlatoIa.AlimentoIa;
import ec.kalo.reconocimiento.internal.motor.PlatoIa.PuntoIa;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Motor principal: Gemini por REST, con el plan gratuito. Pregunta a la vez a varios modelos (cada uno tiene su
 * propia cuota, y el plan gratuito se satura) y se queda con la primera respuesta que sirva; las demás se cancelan.
 * La clave va en la cabecera {@code x-goog-api-key}, nunca en la URL ni en el log. Pide la respuesta como JSON con
 * un esquema fijo.
 */
@Component
public class GeminiReconocedor implements Reconocedor {

	static final String URL_BASE_POR_DEFECTO = "https://generativelanguage.googleapis.com/v1beta/models/";

	/** Nombre de modelo como los de Google ("gemini-3.1-flash-lite"): así no se puede meter nada raro en la URL. */
	private static final String PATRON_MODELO = "[a-z0-9.-]+";

	/** Un fallo pasajero (503 o de red) antes de esto se reintenta una vez, con el tiempo que quede. */
	static final Duration REINTENTAR_SI_FALLA_ANTES_DE = Duration.ofMillis(1500);

	/** Gemini responde 503 cuando tiene mucha demanda: suele pasar al repetir. */
	private static final int SOBRECARGADO = 503;

	/** Gemini da el centro de cada alimento de 0 a 1000; la API lo devuelve de 0 a 1. */
	private static final double ESCALA_DEL_PUNTO = 1000;

	static final String INSTRUCCION = """
			Eres un nutricionista. Identifica cada alimento distinto del plato principal (proteína, guarnición, \
			fruta, salsa) con gramos estimados, kcal y macros (proteínas, carbohidratos y grasas en gramos) de la \
			cantidad que se ve, y el centro de cada uno en la foto: x de 0 (izquierda) a 1000 (derecha) e y de 0 \
			(arriba) a 1000 (abajo). Para estimar las porciones, ten en cuenta que el plato suele medir unos 26 cm. \
			Da también un nombre corto del plato y un puntaje de salud del 1 (poco saludable) al 10 (muy \
			saludable). Responde en español.""";

	private static final String ESQUEMA = """
			{
			  "type": "OBJECT",
			  "properties": {
			    "plato": {"type": "STRING"},
			    "alimentos": {
			      "type": "ARRAY",
			      "items": {
			        "type": "OBJECT",
			        "properties": {
			          "nombre": {"type": "STRING"},
			          "gramos": {"type": "NUMBER"},
			          "kcal": {"type": "NUMBER"},
			          "proteinas": {"type": "NUMBER"},
			          "carbohidratos": {"type": "NUMBER"},
			          "grasas": {"type": "NUMBER"},
			          "punto": {
			            "type": "OBJECT",
			            "properties": {"x": {"type": "INTEGER"}, "y": {"type": "INTEGER"}},
			            "required": ["x", "y"]
			          }
			        },
			        "required": ["nombre", "gramos", "kcal", "proteinas", "carbohidratos", "grasas", "punto"]
			      }
			    },
			    "puntajeSalud": {"type": "INTEGER"}
			  },
			  "required": ["plato", "alimentos", "puntajeSalud"]
			}""";

	private static final Logger log = LoggerFactory.getLogger(GeminiReconocedor.class);

	private final HttpClient cliente = HttpClient.newHttpClient();
	private final JsonMapper json = JsonMapper.shared();
	private final String clave;
	private final String urlBase;
	private final List<String> modelos;

	/** {@code modelos} sale de {@code kalo.gemini.modelos} en application.properties. */
	public GeminiReconocedor(@Value("${GEMINI_API_KEY:}") String clave,
			@Value("${kalo.gemini.url-base:" + URL_BASE_POR_DEFECTO + "}") String urlBase,
			@Value("${kalo.gemini.modelos}") List<String> modelos) {
		this.clave = clave.strip();
		this.urlBase = urlBase;
		this.modelos = modelos.stream().map(String::strip).filter(modelo -> !modelo.isEmpty()).toList();
		if (this.modelos.isEmpty() || !this.modelos.stream().allMatch(modelo -> modelo.matches(PATRON_MODELO))) {
			throw new IllegalStateException("kalo.gemini.modelos debe tener al menos un modelo, con letras minúsculas, "
					+ "números, puntos y guiones (por ejemplo, gemini-3.1-flash-lite).");
		}
		if (this.clave.isEmpty()) {
			log.info("Sin GEMINI_API_KEY: el reconocimiento de fotos usa solo el modelo de Apple.");
		}
	}

	@Override
	public String fuente() {
		return "gemini";
	}

	@Override
	public boolean disponible() {
		return !clave.isEmpty();
	}

	/** Una carrera entre los modelos. Cancelar el resultado cancela las peticiones que sigan en curso. */
	@Override
	public CompletableFuture<PlatoIa> reconocer(byte[] foto, Duration limite) {
		String cuerpo = cuerpo(foto);
		long inicio = System.nanoTime();
		var carrera = Carrera.primeraValida(modelos.stream().map(modelo -> conReintento(modelo, cuerpo, limite, inicio))
			.toList());
		var resultado = new CompletableFuture<PlatoIa>();
		carrera.whenComplete((ganador, error) -> {
			if (error != null) {
				resultado.completeExceptionally(error);
				return;
			}
			log.info("Gemini: respondió primero {} en {} ms", modelos.get(ganador.posicion()), milisegundosDesde(inicio));
			resultado.complete(ganador.valor());
		});
		resultado.whenComplete((plato, error) -> {
			if (resultado.isCancelled()) {
				carrera.cancel(true);
			}
		});
		return resultado;
	}

	/**
	 * Un modelo: si el primer intento falla rápido por algo pasajero, reintenta una vez dentro del mismo límite.
	 * Cancelar el resultado cancela la petición HTTP en curso.
	 */
	private CompletableFuture<PlatoIa> conReintento(String modelo, String cuerpo, Duration limite, long inicio) {
		var resultado = new CompletableFuture<PlatoIa>();
		var enCurso = new AtomicReference<CompletableFuture<HttpResponse<String>>>();
		intentar(modelo, cuerpo, limite, enCurso).whenComplete((plato, error) -> {
			if (error == null) {
				resultado.complete(plato);
				return;
			}
			Throwable causa = Carrera.desenvolver(error);
			Duration usado = Duration.ofNanos(System.nanoTime() - inicio);
			Duration restante = limite.minus(usado);
			if (resultado.isDone() || !esPasajero(causa) || usado.compareTo(REINTENTAR_SI_FALLA_ANTES_DE) >= 0
					|| !restante.isPositive()) {
				resultado.completeExceptionally(causa);
				return;
			}
			log.info("Gemini {} falló en {} ms ({}); se reintenta una vez", modelo, usado.toMillis(), motivo(causa));
			intentar(modelo, cuerpo, restante, enCurso).whenComplete((otroPlato, otroError) -> {
				if (otroError == null) {
					resultado.complete(otroPlato);
				}
				else {
					resultado.completeExceptionally(Carrera.desenvolver(otroError));
				}
			});
		});
		resultado.whenComplete((plato, error) -> {
			if (resultado.isCancelled() && enCurso.get() != null) {
				enCurso.get().cancel(true);
			}
		});
		return resultado;
	}

	private CompletableFuture<PlatoIa> intentar(String modelo, String cuerpo, Duration limite,
			AtomicReference<CompletableFuture<HttpResponse<String>>> enCurso) {
		HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlBase + modelo + ":generateContent"))
			.timeout(limite)
			.header("x-goog-api-key", clave)
			.header("Content-Type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(cuerpo))
			.build();
		CompletableFuture<HttpResponse<String>> http = cliente.sendAsync(peticion, HttpResponse.BodyHandlers.ofString());
		enCurso.set(http);
		return http.thenApply(respuesta -> leer(modelo, respuesta));
	}

	private static long milisegundosDesde(long inicio) {
		return Duration.ofNanos(System.nanoTime() - inicio).toMillis();
	}

	/** Un 503 o un error de red; no un 4xx (clave mala, petición inválida) ni un JSON que no sirve. */
	private static boolean esPasajero(Throwable causa) {
		return causa instanceof FalloDelMotor fallo ? fallo.esPasajero() : causa instanceof IOException;
	}

	private static String motivo(Throwable causa) {
		return causa instanceof FalloDelMotor fallo ? fallo.getMessage() : causa.getClass().getSimpleName();
	}

	private String cuerpo(byte[] foto) {
		var partes = List.of(new Parte(INSTRUCCION, null),
				new Parte(null, new DatosEnLinea("image/jpeg", Base64.getEncoder().encodeToString(foto))));
		var configuracion = new Configuracion("application/json", json.readTree(ESQUEMA),
				Map.of("thinkingLevel", "minimal"));
		return json.writeValueAsString(new Peticion(List.of(new Contenido(partes)), configuracion));
	}

	/** Solo el código HTTP y el tipo de error llegan al log; la respuesta de Gemini nunca. */
	private PlatoIa leer(String modelo, HttpResponse<String> respuesta) {
		if (respuesta.statusCode() != 200) {
			throw new FalloDelMotor(modelo + " respondió " + respuesta.statusCode(), respuesta.statusCode() == SOBRECARGADO);
		}
		try {
			PlatoIa plato = json.readValue(texto(json.readValue(respuesta.body(), RespuestaGemini.class)), PlatoIa.class);
			if (plato == null) {
				throw new FalloDelMotor("Gemini devolvió un plato vacío");
			}
			return enEscalaDeUno(plato);
		}
		catch (JacksonException invalido) {
			throw new FalloDelMotor("Gemini devolvió un JSON que no sirve", invalido);
		}
	}

	/** El texto de la primera respuesta, que es el JSON pedido. */
	private static String texto(RespuestaGemini respuesta) {
		return Optional.ofNullable(respuesta)
			.map(RespuestaGemini::candidates)
			.flatMap(candidatos -> candidatos.stream().filter(Objects::nonNull).findFirst())
			.map(Candidato::content)
			.map(Contenido::parts)
			.flatMap(partes -> partes.stream().filter(Objects::nonNull).findFirst())
			.map(Parte::text)
			.orElseThrow(() -> new FalloDelMotor("Gemini no devolvió texto"));
	}

	private static PlatoIa enEscalaDeUno(PlatoIa plato) {
		if (plato.alimentos() == null) {
			return plato;
		}
		List<AlimentoIa> alimentos = plato.alimentos().stream()
			.map(a -> a == null || a.punto() == null ? a : new AlimentoIa(a.nombre(), a.gramos(), a.kcal(),
					a.proteinas(), a.carbohidratos(), a.grasas(), dividir(a.punto())))
			.toList();
		return new PlatoIa(plato.plato(), alimentos, plato.puntajeSalud());
	}

	private static PuntoIa dividir(PuntoIa punto) {
		return new PuntoIa(punto.x() == null ? null : punto.x() / ESCALA_DEL_PUNTO,
				punto.y() == null ? null : punto.y() / ESCALA_DEL_PUNTO);
	}

	// ---------- JSON de la API de Gemini (los mismos registros sirven para la petición y la respuesta) ----------

	record Peticion(List<Contenido> contents, Configuracion generationConfig) {
	}

	record Configuracion(String responseMimeType, JsonNode responseSchema, Map<String, String> thinkingConfig) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Contenido(List<Parte> parts) {
	}

	@JsonInclude(JsonInclude.Include.NON_NULL)
	@JsonIgnoreProperties(ignoreUnknown = true)
	record Parte(String text, DatosEnLinea inlineData) {
	}

	record DatosEnLinea(String mimeType, String data) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record RespuestaGemini(List<Candidato> candidates) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Candidato(Contenido content) {
	}
}
