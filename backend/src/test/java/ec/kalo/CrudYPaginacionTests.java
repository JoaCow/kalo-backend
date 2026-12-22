package ec.kalo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Los PUT de comidas, pesos y rutinas, la paginación de los listados y el 409 por restricciones de la base, contra
 * PostgreSQL ({@code kalo_tests}, que se vacía antes de cada test; si no existe, se omiten).
 */
@SpringBootTest(properties = { "spring.datasource.url=" + CrudYPaginacionTests.URL_BASE_DE_PRUEBAS,
		"KALO_JWT_SECRETO=" + TokensDePrueba.SECRETO })
@AutoConfigureMockMvc
@Import(ConTokenDelUsuarioPrincipal.class)
class CrudYPaginacionTests {

	static final String URL_BASE_DE_PRUEBAS = "jdbc:postgresql://localhost:5432/kalo_tests";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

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
	}

	// ---------- PUT ----------

	@Test
	void editarUnaComidaLaCambiaYLaHaceViajar() throws Exception {
		long id = idDe(json(post("/api/v1/comidas"), "{\"nombre\": \"Arroz\", \"kcalPor100Gramos\": 130, \"gramos\": 150, "
				+ "\"consumidaEn\": \"2026-12-10T13:00:00\"}"));
		long versionAntes = version("comidas", id);

		json(put("/api/v1/comidas/{id}", id), "{\"nombre\": \"Arroz integral\", \"kcalPor100Gramos\": 110, \"gramos\": 200}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.nombre").value("Arroz integral"))
			.andExpect(jsonPath("$.calorias").value(220.0))
			.andExpect(jsonPath("$.consumidaEn").value("2026-12-10T13:00:00"));

		assertThat(version("comidas", id)).as("la base le dio una versión nueva").isGreaterThan(versionAntes);
		assertThat(jdbc.queryForObject("SELECT modificado_en > LOCALTIMESTAMP - INTERVAL '1 minute' FROM comidas WHERE id = ?",
				Boolean.class, id)).isTrue();
		mvc.perform(post("/api/v1/sincronizacion").contentType(MediaType.APPLICATION_JSON)
				.content("{\"desde\": " + versionAntes + ", \"cambios\": {}}"))
			.andExpect(jsonPath("$.cambios.comidas[0].nombre").value("Arroz integral"));
	}

	@Test
	void editarUnaComidaQueNoExisteOEsInvalida() throws Exception {
		String valida = "{\"nombre\": \"X\", \"kcalPor100Gramos\": 1, \"gramos\": 1}";
		json(put("/api/v1/comidas/999"), valida).andExpect(status().isNotFound());

		long id = idDe(json(post("/api/v1/comidas"), valida));
		json(put("/api/v1/comidas/{id}", id), "{\"nombre\": \" \", \"kcalPor100Gramos\": 1, \"gramos\": 0}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail", containsString("Los gramos deben ser mayores que 0.")));
		json(put("/api/v1/comidas/{id}", id), "{\"nombre\": \"X\", \"kcalPor100Gramos\": 1, \"gramos\": 1, "
				+ "\"codigoBarras\": \"7861234567890\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("El producto 7861234567890 no existe."));

		mvc.perform(delete("/api/v1/comidas/{id}", id));
		json(put("/api/v1/comidas/{id}", id), valida).andExpect(status().isNotFound());
	}

	@Test
	void editarUnPeso() throws Exception {
		long id = idDe(json(post("/api/v1/pesos"), "{\"kilos\": 72.5, \"fecha\": \"2026-12-10\"}"));
		long versionAntes = version("registros_peso", id);

		json(put("/api/v1/pesos/{id}", id), "{\"kilos\": 71.8}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.kilos").value(71.8))
			.andExpect(jsonPath("$.fecha").value("2026-12-10"));
		assertThat(version("registros_peso", id)).isGreaterThan(versionAntes);

		json(put("/api/v1/pesos/{id}", id), "{\"kilos\": 10}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("El peso debe estar entre 20 y 400 kg."));
		json(put("/api/v1/pesos/999"), "{\"kilos\": 70}").andExpect(status().isNotFound());
	}

	@Test
	void editarUnaRutinaCompletaConservaLosEjerciciosDelMismoNombre() throws Exception {
		String creada = cuerpo(json(post("/api/v1/rutinas"), "{\"nombre\": \"Piernas\", \"ejercicios\": ["
				+ "{\"nombre\": \"Sentadilla\", \"series\": 3, \"repeticiones\": 10}, "
				+ "{\"nombre\": \"Prensa\", \"series\": 3, \"repeticiones\": 12}]}"));
		long rutina = ((Number) JsonPath.read(creada, "$.id")).longValue();
		long sentadilla = ((Number) JsonPath.read(creada, "$.ejercicios[0].id")).longValue();
		long versionAntes = version("rutinas", rutina);

		json(put("/api/v1/rutinas/{id}", rutina), "{\"nombre\": \"Piernas 2\", \"ejercicios\": ["
				+ "{\"nombre\": \"  SENTADILLA \", \"series\": 5, \"repeticiones\": 5, "
				+ "\"musculos\": [{\"musculo\": \"cuadriceps\", \"rol\": \"principal\"}]}, "
				+ "{\"nombre\": \"Zancada\", \"series\": 3, \"repeticiones\": 12}]}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.nombre").value("Piernas 2"))
			.andExpect(jsonPath("$.ejercicios[*].nombre").value(contains("SENTADILLA", "Zancada")))
			.andExpect(jsonPath("$.ejercicios[0].id").value(sentadilla))
			.andExpect(jsonPath("$.ejercicios[0].series").value(5))
			.andExpect(jsonPath("$.ejercicios[0].musculos[0].musculo").value("cuadriceps"))
			.andExpect(jsonPath("$.ejercicios[1].id").isNumber());
		assertThat(version("rutinas", rutina)).isGreaterThan(versionAntes);
		mvc.perform(get("/api/v1/rutinas")).andExpect(jsonPath("$[0].ejercicios", hasSize(2)));

		json(put("/api/v1/rutinas/{id}", rutina), "{\"nombre\": \"P\", \"ejercicios\": []}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Agrega al menos un ejercicio."));
		json(put("/api/v1/rutinas/{id}", rutina), "{\"nombre\": \"P\", \"ejercicios\": [{\"nombre\": \"Remo\", \"series\": 3, "
				+ "\"repeticiones\": 10, \"musculos\": [{\"musculo\": \"cuello\", \"rol\": \"principal\"}]}]}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("El músculo «cuello» no existe."));
		mvc.perform(get("/api/v1/rutinas")).andExpect(jsonPath("$[0].nombre").value("Piernas 2"));
		json(put("/api/v1/rutinas/999"), "{\"nombre\": \"P\", \"ejercicios\": [{\"nombre\": \"Remo\", \"series\": 3, "
				+ "\"repeticiones\": 10}]}")
			.andExpect(status().isNotFound());
	}

	// ---------- paginación ----------

	@Test
	void lasComidasSePaginanDeLaMasRecienteALaMasAntigua() throws Exception {
		LocalDateTime base = LocalDateTime.of(2026, 12, 1, 8, 0);
		for (int i = 0; i < 25; i++) {
			json(post("/api/v1/comidas"), "{\"nombre\": \"Comida " + i + "\", \"kcalPor100Gramos\": 100, \"gramos\": 100, "
					+ "\"consumidaEn\": \"" + base.plusHours(i) + "\"}");
		}

		mvc.perform(get("/api/v1/comidas").param("pagina", "0").param("tamano", "10"))
			.andExpect(status().isOk())
			.andExpect(header().string("X-Total-Count", "25"))
			.andExpect(jsonPath("$", hasSize(10)))
			.andExpect(jsonPath("$[0].nombre").value("Comida 24"))
			.andExpect(jsonPath("$[9].nombre").value("Comida 15"));
		mvc.perform(get("/api/v1/comidas").param("pagina", "2").param("tamano", "10"))
			.andExpect(jsonPath("$", hasSize(5)))
			.andExpect(jsonPath("$[4].nombre").value("Comida 0"));
		// El 2 de diciembre caen las comidas 16 a 24 (de las 00:00 a las 08:00).
		mvc.perform(get("/api/v1/comidas").param("tamano", "100").param("fecha", "2026-12-02"))
			.andExpect(header().string("X-Total-Count", "9"))
			.andExpect(jsonPath("$[0].nombre").value("Comida 24"))
			.andExpect(jsonPath("$[8].nombre").value("Comida 16"));
		mvc.perform(get("/api/v1/comidas").param("pagina", "0"))
			.andExpect(header().string("X-Total-Count", "25"))
			.andExpect(jsonPath("$", hasSize(20)));

		// Sin pagina ni tamano, la forma de siempre: el resumen de un día.
		mvc.perform(get("/api/v1/comidas").param("fecha", "2026-12-01"))
			.andExpect(header().doesNotExist("X-Total-Count"))
			.andExpect(jsonPath("$.comidas", hasSize(16)))
			.andExpect(jsonPath("$.totalCalorias").value(1600.0));
	}

	@Test
	void losLimitesDeLaPaginacion() throws Exception {
		for (String[] malo : new String[][] { { "tamano", "0" }, { "tamano", "101" } }) {
			mvc.perform(get("/api/v1/comidas").param(malo[0], malo[1]))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("El tamaño de página debe estar entre 1 y 100."));
			mvc.perform(get("/api/v1/pesos").param(malo[0], malo[1])).andExpect(status().isBadRequest());
		}
		mvc.perform(get("/api/v1/pesos").param("pagina", "-1"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("La página debe ser 0 o mayor."));
		mvc.perform(get("/api/v1/comidas").param("tamano", "100")).andExpect(status().isOk());
	}

	@Test
	void losPesosSePaginanDelMasRecienteAlMasAntiguo() throws Exception {
		for (String fecha : new String[] { "2026-12-08", "2026-12-10", "2026-12-09" }) {
			json(post("/api/v1/pesos"), "{\"kilos\": 72, \"fecha\": \"" + fecha + "\"}");
		}

		mvc.perform(get("/api/v1/pesos").param("tamano", "2"))
			.andExpect(header().string("X-Total-Count", "3"))
			.andExpect(jsonPath("$[*].fecha").value(contains("2026-12-10", "2026-12-09")));
		mvc.perform(get("/api/v1/pesos"))
			.andExpect(header().doesNotExist("X-Total-Count"))
			.andExpect(jsonPath("$", hasSize(3)));
	}

	// ---------- 409 ----------

	@Test
	void unIdRepetidoQueChocaConLaBaseEsUn409SinSql() throws Exception {
		String ejercicio = "{\"id\": \"" + UUID.randomUUID() + "\", \"nombre\": \"Sentadilla\", \"series\": 3, \"repeticiones\": 10}";
		String hace = LocalDateTime.now().minusMinutes(5).toString();
		String rutinas = "[" + rutina(ejercicio, hace) + ", " + rutina(ejercicio, hace) + "]";

		String detalle = cuerpo(mvc.perform(post("/api/v1/sincronizacion").contentType(MediaType.APPLICATION_JSON)
				.content("{\"desde\": 0, \"cambios\": {\"rutinas\": " + rutinas + "}}"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value(containsString("chocan con otros ya guardados"))));

		assertThat(detalle).doesNotContainIgnoringCase("insert").doesNotContain("ux_").doesNotContain("uuid")
			.doesNotContain("Sentadilla");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM rutinas", Integer.class)).as("todo o nada").isZero();
		mvc.perform(get("/api/v1/rutinas")).andExpect(jsonPath("$", not(hasSize(1))));
	}

	// ---------- ayudas ----------

	private ResultActions json(MockHttpServletRequestBuilder peticion, String cuerpo) throws Exception {
		return mvc.perform(peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo));
	}

	private long version(String tabla, long id) {
		return jdbc.queryForObject("SELECT version FROM " + tabla + " WHERE id = ?", Long.class, id);
	}

	private static String rutina(String ejercicio, String modificadoEn) {
		return "{\"id\": \"" + UUID.randomUUID() + "\", \"nombre\": \"Piernas\", \"ejercicios\": [" + ejercicio
				+ "], \"modificadoEn\": \"" + modificadoEn + "\", \"borrado\": false}";
	}

	private static long idDe(ResultActions respuesta) throws Exception {
		return ((Number) JsonPath.read(cuerpo(respuesta), "$.id")).longValue();
	}

	private static String cuerpo(ResultActions respuesta) throws Exception {
		return respuesta.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}
}
