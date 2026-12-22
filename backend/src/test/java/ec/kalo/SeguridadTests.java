package ec.kalo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Login con JWT, roles y aislamiento entre usuarios, de punta a punta contra PostgreSQL ({@code kalo_tests}). Aquí
 * ninguna petición lleva token salvo que el test lo ponga.
 */
@SpringBootTest(properties = { "spring.datasource.url=" + SeguridadTests.URL_BASE_DE_PRUEBAS,
		"KALO_JWT_SECRETO=" + TokensDePrueba.SECRETO })
@AutoConfigureMockMvc
class SeguridadTests {

	static final String URL_BASE_DE_PRUEBAS = "jdbc:postgresql://localhost:5432/kalo_tests";
	private static final String SIN_TOKEN = "Falta el token, venció o no es válido. Inicia sesión otra vez.";
	private static final String CREDENCIALES = "Usuario o contraseña incorrectos.";
	/** Cada test usa otra IP de origen: el límite de intentos por IP vive en memoria y lo comparten los tests. */
	private static final AtomicInteger IP = new AtomicInteger(10);

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private JwtEncoder codificador;

	private String ip;

	@BeforeAll
	static void hayBaseDePruebas() {
		try (var conexion = DriverManager.getConnection(URL_BASE_DE_PRUEBAS, System.getenv("USER"), "")) {
			assumeTrue(conexion.isValid(2));
		}
		catch (SQLException noHay) {
			assumeTrue(false, "Se omite: falta PostgreSQL con la base kalo_tests (createdb kalo_tests).");
		}
	}

	@BeforeEach
	void vaciarLaBase() {
		jdbc.execute("TRUNCATE comidas, registros_peso, ejercicios, rutinas, series_realizadas, productos_propios, ajustes, "
				+ "ejercicio_musculos, ejercicios_catalogo");
		jdbc.execute("DELETE FROM usuarios WHERE id <> 1");
		ip = "10.0.0." + IP.incrementAndGet();
	}

	// ---------- 401 y 403 ----------

	@Test
	void sinTokenOConUnTokenMaloEs401EnEspanol() throws Exception {
		for (RequestBuilder sinToken : new RequestBuilder[] { get("/api/v1/comidas"),
				get("/api/v1/no-existe"), post("/api/v1/sincronizacion"), multipart("/api/v1/reconocimiento"),
				get("/api/v1/auth/yo") }) {
			mvc.perform(sinToken)
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value(SIN_TOKEN));
		}

		String bueno = token(1, "principal", "ADMIN", Instant.now(), Instant.now().plus(Duration.ofHours(1)));
		String alterado = bueno.substring(0, bueno.length() - 4) + (bueno.endsWith("AAAA") ? "BBBB" : "AAAA");
		String vencido = token(1, "principal", "ADMIN", Instant.now().minus(Duration.ofDays(8)),
				Instant.now().minus(Duration.ofDays(1)));
		String otroSecreto = bueno.substring(0, bueno.lastIndexOf('.')) + ".firma-falsa";
		for (String malo : new String[] { alterado, vencido, otroSecreto, "no-es-un-jwt" }) {
			mvc.perform(get("/api/v1/comidas").header(HttpHeaders.AUTHORIZATION, "Bearer " + malo))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value(SIN_TOKEN));
		}
		mvc.perform(get("/api/v1/comidas").header(HttpHeaders.AUTHORIZATION, "Bearer " + bueno))
			.andExpect(status().isOk());
	}

	@Test
	void unUsuarioNoEntraAAdministracion() throws Exception {
		String usuario = registrar("ana.perez", "contrasena-segura");

		mvc.perform(get("/api/v1/admin/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + usuario))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.detail").value("No tienes permiso para esta acción."));

		String admin = token(1, "principal", "ADMIN", Instant.now(), Instant.now().plus(Duration.ofHours(1)));
		mvc.perform(get("/api/v1/admin/usuarios").param("tamano", "1").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin))
			.andExpect(status().isOk())
			.andExpect(header().string("X-Total-Count", "2"))
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id").value(1))
			.andExpect(jsonPath("$[0].passwordHash").doesNotExist());
	}

	// ---------- registro y login ----------

	@Test
	void registroDevuelveElTokenYNoRepiteNombres() throws Exception {
		String cuerpo = cuerpo(json(post("/api/v1/auth/registro"), credenciales("  Ana.Perez ", "contrasena-segura"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.token").isString())
			.andExpect(jsonPath("$.expiraEn").isString())
			.andExpect(jsonPath("$.usuario.nombreUsuario").value("ana.perez"))
			.andExpect(jsonPath("$.usuario.rol").value("USUARIO")));
		Instant expira = Instant.parse(JsonPath.read(cuerpo, "$.expiraEn"));
		assertThat(Duration.between(Instant.now(), expira)).isBetween(Duration.ofDays(7).minusMinutes(1), Duration.ofDays(7));
		assertThat(jdbc.queryForObject("SELECT password_hash LIKE '$2%' FROM usuarios WHERE nombre_usuario = 'ana.perez'",
				Boolean.class)).as("guardada con BCrypt").isTrue();

		mvc.perform(get("/api/v1/auth/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + JsonPath.read(cuerpo, "$.token")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.nombreUsuario").value("ana.perez"));

		json(post("/api/v1/auth/registro"), credenciales("ANA.PEREZ", "otra-contrasena"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Ese nombre de usuario ya está en uso."));
	}

	@Test
	void registroValidaNombreYContrasena() throws Exception {
		String nombre = "El nombre de usuario debe tener de 3 a 30 caracteres: letras sin tilde, números, punto o guion bajo.";
		String contrasena = "La contraseña debe tener de 8 a 72 bytes (las letras con tilde y los emojis ocupan más de uno).";
		for (String malo : new String[] { "ab", "a".repeat(31), "josé", "con espacio", "guion-medio" }) {
			json(post("/api/v1/auth/registro"), credenciales(malo, "contrasena-segura"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(nombre));
		}
		for (String mala : new String[] { "1234567", "ñ".repeat(37) }) {
			json(post("/api/v1/auth/registro"), credenciales("ana", mala))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value(contrasena));
		}
		json(post("/api/v1/auth/registro"), credenciales("ana", "ñ".repeat(36))).andExpect(status().isCreated());
	}

	@Test
	void loginCorrectoYFallosIgualesExistaONoElUsuario() throws Exception {
		registrar("luis_2", "contrasena-segura");

		json(post("/api/v1/auth/login"), credenciales("LUIS_2", "contrasena-segura"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.usuario.nombreUsuario").value("luis_2"));

		String contrasenaMala = cuerpo(json(post("/api/v1/auth/login"), credenciales("luis_2", "otra-contrasena"))
			.andExpect(status().isUnauthorized()));
		String usuarioInexistente = cuerpo(json(post("/api/v1/auth/login"), credenciales("nadie_99", "contrasena-segura"))
			.andExpect(status().isUnauthorized()));
		assertThat(usuarioInexistente).isEqualTo(contrasenaMala).contains(CREDENCIALES);
		// El usuario 1 todavía sin contraseña (sin administrador configurado) tampoco entra.
		json(post("/api/v1/auth/login"), credenciales("principal", "cualquier-cosa")).andExpect(status().isUnauthorized());
	}

	@Test
	void conCincoFallosSeguidosEl6toEsUn429() throws Exception {
		registrar("marta", "contrasena-segura");
		for (int i = 0; i < 5; i++) {
			json(post("/api/v1/auth/login"), credenciales("marta", "mala-" + i)).andExpect(status().isUnauthorized());
		}

		json(post("/api/v1/auth/login"), credenciales("marta", "contrasena-segura"))
			.andExpect(status().isTooManyRequests())
			.andExpect(header().exists(HttpHeaders.RETRY_AFTER))
			.andExpect(jsonPath("$.detail").value("Demasiados intentos fallidos. Espera unos minutos e intenta otra vez."));
		// Desde la misma IP, otro usuario también queda frenado.
		json(post("/api/v1/auth/login"), credenciales("otra_persona", "x")).andExpect(status().isTooManyRequests());
	}

	// ---------- aislamiento ----------

	@Test
	void unUsuarioNuncaVeNiTocaLosDatosDeOtro() throws Exception {
		String ana = registrar("ana", "contrasena-segura");
		String beto = registrar("beto", "contrasena-segura");
		String hoy = LocalDateTime.now().minusMinutes(30).toString();

		json(peticion("/api/v1/alimentos/7861000000017", "PUT", ana), "{\"nombre\": \"Avena\", \"kcalPor100Gramos\": 389}")
			.andExpect(status().isOk());
		long comida = idDe(json(peticion("/api/v1/comidas", "POST", ana), "{\"nombre\": \"Avena\", \"kcalPor100Gramos\": 389, "
				+ "\"gramos\": 40, \"consumidaEn\": \"" + hoy + "\", \"codigoBarras\": \"7861000000017\"}"));
		String rutina = cuerpo(json(peticion("/api/v1/rutinas", "POST", ana), "{\"nombre\": \"Piernas\", \"ejercicios\": "
				+ "[{\"nombre\": \"Sentadilla\", \"series\": 3, \"repeticiones\": 10}]}"));
		long ejercicio = ((Number) JsonPath.read(rutina, "$.ejercicios[0].id")).longValue();
		json(peticion("/api/v1/pesos", "POST", ana), "{\"kilos\": 60}").andExpect(status().isCreated());

		// Beto no ve nada de Ana…
		mvc.perform(conToken(get("/api/v1/comidas"), beto)).andExpect(jsonPath("$.comidas", empty()));
		mvc.perform(conToken(get("/api/v1/rutinas"), beto)).andExpect(jsonPath("$", empty()));
		mvc.perform(conToken(get("/api/v1/pesos"), beto)).andExpect(jsonPath("$", empty()));
		json(peticion("/api/v1/sincronizacion", "POST", beto), "{\"desde\": 0, \"cambios\": {}}")
			.andExpect(jsonPath("$.cambios.comidas", empty()))
			.andExpect(jsonPath("$.cambios.rutinas", empty()))
			.andExpect(jsonPath("$.cambios.pesos", empty()))
			.andExpect(jsonPath("$.cambios.productos", empty()));
		mvc.perform(conToken(get("/api/v1/alimentos/7861000000017"), beto)).andExpect(status().isNotFound());

		// …y lo de Ana no existe para él: 404, no 403.
		json(put("/api/v1/comidas/{id}", comida), "{\"nombre\": \"X\", \"kcalPor100Gramos\": 1, \"gramos\": 1}", beto)
			.andExpect(status().isNotFound());
		mvc.perform(conToken(delete("/api/v1/comidas/{id}", comida), beto)).andExpect(status().isNotFound());
		mvc.perform(conToken(get("/api/v1/ejercicios/{id}/progreso", ejercicio), beto)).andExpect(status().isNotFound());
		json(peticion("/api/v1/comidas", "POST", beto), "{\"nombre\": \"X\", \"kcalPor100Gramos\": 1, \"gramos\": 1, "
				+ "\"codigoBarras\": \"7861000000017\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("El producto 7861000000017 no existe."));

		// El mismo código de barras puede estar en el catálogo de los dos.
		json(peticion("/api/v1/alimentos/7861000000017", "PUT", beto), "{\"nombre\": \"Avena de Beto\", \"kcalPor100Gramos\": 380}")
			.andExpect(status().isOk());
		mvc.perform(conToken(get("/api/v1/alimentos/7861000000017"), ana)).andExpect(jsonPath("$.nombre").value("Avena"));
		mvc.perform(conToken(get("/api/v1/comidas"), ana)).andExpect(jsonPath("$.comidas", hasSize(1)));
		mvc.perform(conToken(get("/api/v1/ejercicios/{id}/progreso", ejercicio), ana)).andExpect(status().isOk());
		assertThat(jdbc.queryForObject("SELECT count(*) FROM productos_propios WHERE codigo_barras = '7861000000017'",
				Integer.class)).isEqualTo(2);
	}

	@Test
	void unIdDeOtroUsuarioEnLaSincronizacionNoLoPisa() throws Exception {
		String ana = registrar("ana", "contrasena-segura");
		String beto = registrar("beto", "contrasena-segura");
		String id = UUID.randomUUID().toString();
		String comida = "{\"comidas\": [{\"id\": \"" + id + "\", \"nombre\": \"%s\", \"kcalPor100Gramos\": 50, \"gramos\": 300, "
				+ "\"consumidaEn\": \"" + LocalDateTime.now().minusHours(1) + "\", \"modificadoEn\": \"%s\", \"borrado\": false}]}";

		json(peticion("/api/v1/sincronizacion", "POST", ana), "{\"desde\": 0, \"cambios\": "
				+ comida.formatted("De Ana", LocalDateTime.now().minusMinutes(20)) + "}").andExpect(status().isOk());
		json(peticion("/api/v1/sincronizacion", "POST", beto), "{\"desde\": 0, \"cambios\": "
				+ comida.formatted("De Beto", LocalDateTime.now().minusMinutes(10)) + "}").andExpect(status().isConflict());

		json(peticion("/api/v1/sincronizacion", "POST", ana), "{\"desde\": 0, \"cambios\": {}}")
			.andExpect(jsonPath("$.cambios.comidas[0].nombre").value("De Ana"));
	}

	// ---------- ayudas ----------

	private String registrar(String nombre, String contrasena) throws Exception {
		return JsonPath.read(cuerpo(json(post("/api/v1/auth/registro"), credenciales(nombre, contrasena))
			.andExpect(status().isCreated())), "$.token");
	}

	private String token(long id, String nombre, String rol, Instant emitido, Instant vence) {
		return TokensDePrueba.token(codificador, id, nombre, rol, emitido, vence);
	}

	private static String credenciales(String nombre, String contrasena) {
		return "{\"nombreUsuario\": \"" + nombre + "\", \"contrasena\": \"" + contrasena + "\"}";
	}

	/** Una petición con cuerpo JSON y método dado, con el token de ese usuario. */
	private static MockHttpServletRequestBuilder peticion(String ruta, String metodo, String token) {
		MockHttpServletRequestBuilder peticion = metodo.equals("PUT") ? put(ruta) : post(ruta);
		return conToken(peticion, token);
	}

	private static MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder peticion, String token) {
		return peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
	}

	private ResultActions json(MockHttpServletRequestBuilder peticion, String cuerpo) throws Exception {
		return mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo).with(origen -> {
			origen.setRemoteAddr(ip);
			return origen;
		}));
	}

	private ResultActions json(MockHttpServletRequestBuilder peticion, String cuerpo, String token) throws Exception {
		return json(conToken(peticion, token), cuerpo);
	}

	private static long idDe(ResultActions respuesta) throws Exception {
		return ((Number) JsonPath.read(cuerpo(respuesta), "$.id")).longValue();
	}

	private static String cuerpo(ResultActions respuesta) throws Exception {
		return respuesta.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}
}
