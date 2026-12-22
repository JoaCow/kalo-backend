package ec.kalo.sincronizacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.jayway.jsonpath.JsonPath;
import ec.kalo.ConTokenDelUsuarioPrincipal;
import ec.kalo.TokensDePrueba;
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
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Prueba la sincronización completa contra PostgreSQL, porque las versiones y el bloqueo los pone la base. Usa una
 * base aparte, {@code kalo_tests}, que se vacía antes de cada test; si no existe, estos tests se omiten.
 */
@SpringBootTest(properties = { "spring.datasource.url=" + SincronizacionTests.URL_BASE_DE_PRUEBAS,
		"KALO_JWT_SECRETO=" + TokensDePrueba.SECRETO })
@AutoConfigureMockMvc
@Import(ConTokenDelUsuarioPrincipal.class)
class SincronizacionTests {

	static final String URL_BASE_DE_PRUEBAS = "jdbc:postgresql://localhost:5432/kalo_tests";
	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private TransactionTemplate transaccion;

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

	@Test
	void laPrimeraSincronizacionRecibeLoQueYaExistia() throws Exception {
		mvc.perform(post("/api/v1/comidas").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\": \"Arroz\", \"kcalPor100Gramos\": 130, \"gramos\": 150}"));
		mvc.perform(post("/api/v1/pesos").contentType(MediaType.APPLICATION_JSON).content("{\"kilos\": 72.5}"));
		long ejercicio = crearRutinaPorLaRutaAnterior("Piernas", "Sentadilla");
		mvc.perform(post("/api/v1/ejercicios/{id}/series", ejercicio).contentType(MediaType.APPLICATION_JSON)
				.content("{\"kilos\": 60, \"repeticiones\": 10}"));
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/alimentos/7862127130502")
				.contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \"Agua\", \"kcalPor100Gramos\": 0}"));

		sincronizar(0, "{}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.cursor").value(org.hamcrest.Matchers.greaterThan(0)))
			.andExpect(jsonPath("$.cambios.comidas[0].nombre").value("Arroz"))
			.andExpect(jsonPath("$.cambios.comidas[0].id").isString())
			.andExpect(jsonPath("$.cambios.pesos[0].kilos").value(72.5))
			.andExpect(jsonPath("$.cambios.rutinas[0].ejercicios[0].nombre").value("Sentadilla"))
			.andExpect(jsonPath("$.cambios.series[0].ejercicio").value("Sentadilla"))
			.andExpect(jsonPath("$.cambios.productos[0].codigoBarras").value("7862127130502"));
	}

	@Test
	void creaModificaYBorraDesdeElIphone() throws Exception {
		String id = UUID.randomUUID().toString();
		String hoy = LocalDateTime.now().minusMinutes(30).format(FORMATO);

		sincronizar(0, "{\"comidas\": [" + comida(id, "Sopa", hoy, hace(20), false) + "]}").andExpect(status().isOk());
		resumenDeHoy().andExpect(jsonPath("$.comidas[0].nombre").value("Sopa"));

		sincronizar(0, "{\"comidas\": [" + comida(id, "Sopa de pollo", hoy, hace(10), false) + "]}")
			.andExpect(jsonPath("$.cambios.comidas", hasSize(1)))
			.andExpect(jsonPath("$.cambios.comidas[0].nombre").value("Sopa de pollo"));
		resumenDeHoy().andExpect(jsonPath("$.comidas[0].nombre").value("Sopa de pollo"));

		sincronizar(0, "{\"comidas\": [" + comida(id, "Sopa de pollo", hoy, hace(5), true) + "]}")
			.andExpect(jsonPath("$.cambios.comidas[0].borrado").value(true));
		resumenDeHoy().andExpect(jsonPath("$.comidas", empty()));
	}

	@Test
	void unaRutinaReemplazaSusEjerciciosYLasSeriesVanPorNombre() throws Exception {
		String rutina = UUID.randomUUID().toString();
		String sentadilla = UUID.randomUUID().toString();
		String prensa = UUID.randomUUID().toString();
		String zancada = UUID.randomUUID().toString();

		sincronizar(0, "{\"rutinas\": [" + rutina(rutina, hace(20), ejercicio(sentadilla, "Sentadilla"),
				ejercicio(prensa, "Prensa")) + "], \"series\": [" + serie("  SENTADILLA ", 60, hace(25)) + "]}")
			.andExpect(status().isOk());
		long idSentadilla = idNumericoDelEjercicio("Sentadilla");

		sincronizar(0, "{\"rutinas\": [" + rutina(rutina, hace(10), ejercicio(sentadilla, "Sentadilla"),
				ejercicio(zancada, "Zancada")) + "]}")
			.andExpect(jsonPath("$.cambios.rutinas[0].ejercicios[*].nombre")
				.value(org.hamcrest.Matchers.contains("Sentadilla", "Zancada")));

		assertThat(idNumericoDelEjercicio("Sentadilla")).as("conserva su id en las rutas anteriores").isEqualTo(idSentadilla);
		mvc.perform(get("/api/v1/ejercicios/{id}/progreso", idSentadilla))
			.andExpect(jsonPath("$.historial[0].series[0].kilos").value(60.0));
	}

	@Test
	void enUnConflictoGanaElCambioMasReciente() throws Exception {
		String id = UUID.randomUUID().toString();
		String hoy = hace(60);
		sincronizar(0, "{\"comidas\": [" + comida(id, "Versión de la Mac", hoy, hace(10), false) + "], "
				+ "\"productos\": [" + producto("Agua de la Mac", hace(10)) + "]}");
		long cursor = cursor(sincronizar(0, "{}"));

		// El iPhone trae un cambio más viejo: se ignora y le baja la versión de la Mac.
		sincronizar(cursor, "{\"comidas\": [" + comida(id, "Versión vieja del iPhone", hoy, hace(20), false) + "], "
				+ "\"productos\": [" + producto("Agua vieja del iPhone", hace(20)) + "]}")
			.andExpect(jsonPath("$.cambios.comidas[0].nombre").value("Versión de la Mac"))
			.andExpect(jsonPath("$.cambios.productos[0].nombre").value("Agua de la Mac"));

		// El iPhone trae un cambio más nuevo: gana.
		sincronizar(cursor, "{\"comidas\": [" + comida(id, "Versión nueva del iPhone", hoy, hace(1), false) + "], "
				+ "\"productos\": [" + producto("Agua nueva del iPhone", hace(1)) + "]}")
			.andExpect(jsonPath("$.cambios.comidas[0].nombre").value("Versión nueva del iPhone"))
			.andExpect(jsonPath("$.cambios.productos[0].nombre").value("Agua nueva del iPhone"));
		mvc.perform(get("/api/v1/alimentos/7862127130502")).andExpect(jsonPath("$.nombre").value("Agua nueva del iPhone"));
	}

	@Test
	void unDatoInvalidoNoGuardaNada() throws Exception {
		String enTresMinutos = LocalDateTime.now().plusMinutes(3).format(FORMATO);
		String enDiezMinutos = LocalDateTime.now().plusMinutes(10).format(FORMATO);

		sincronizar(0, "{\"comidas\": [" + comida(UUID.randomUUID().toString(), "Válida", enTresMinutos, hace(1), false)
				+ ", " + comida(UUID.randomUUID().toString(), "Futura", enDiezMinutos, hace(1), false) + "], "
				+ "\"pesos\": [{\"id\": \"" + UUID.randomUUID() + "\", \"kilos\": 5, \"fecha\": \"2026-12-01\", "
				+ "\"modificadoEn\": \"" + hace(1) + "\", \"borrado\": false}]}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("comidas[1]: La comida no puede estar en el futuro. "
					+ "pesos[0]: El peso debe estar entre 20 y 400 kg."));

		sincronizar(0, "{}").andExpect(jsonPath("$.cambios.comidas", empty()));
	}

	@Test
	void elCursorSoloTraeLoNuevo() throws Exception {
		long primero = cursor(sincronizar(0, "{}"));
		mvc.perform(post("/api/v1/pesos").contentType(MediaType.APPLICATION_JSON).content("{\"kilos\": 70}"));

		ResultActions segunda = sincronizar(primero, "{}").andExpect(jsonPath("$.cambios.pesos", hasSize(1)));
		long segundo = cursor(segunda);
		assertThat(segundo).isGreaterThan(primero);

		sincronizar(segundo, "{}")
			.andExpect(jsonPath("$.cambios.pesos", empty()))
			.andExpect(jsonPath("$.cursor").value(segundo));
	}

	@Test
	void loBorradoYaNoApareceEnLasRutasAnteriores() throws Exception {
		mvc.perform(post("/api/v1/pesos").contentType(MediaType.APPLICATION_JSON).content("{\"kilos\": 70}"));
		long ejercicio = crearRutinaPorLaRutaAnterior("Piernas", "Sentadilla");
		long serie = idDe(mvc.perform(post("/api/v1/ejercicios/{id}/series", ejercicio)
				.contentType(MediaType.APPLICATION_JSON).content("{\"kilos\": 60, \"repeticiones\": 10}")));
		String todo = cuerpo(sincronizar(0, "{}"));

		// Borra el peso y la rutina desde el iPhone, y la serie por la ruta anterior.
		String peso = JsonPath.read(todo, "$.cambios.pesos[0].id");
		String rutina = JsonPath.read(todo, "$.cambios.rutinas[0].id");
		String ejercicioId = JsonPath.read(todo, "$.cambios.rutinas[0].ejercicios[0].id");
		sincronizar(0, "{\"pesos\": [{\"id\": \"" + peso + "\", \"kilos\": 70, \"fecha\": \"2026-12-01\", "
				+ "\"modificadoEn\": \"" + LocalDateTime.now().format(FORMATO) + "\", \"borrado\": true}], "
				+ "\"rutinas\": [" + rutina(rutina, LocalDateTime.now().format(FORMATO), true,
						ejercicio(ejercicioId, "Sentadilla")) + "]}")
			.andExpect(status().isOk());
		mvc.perform(get("/api/v1/ejercicios/{id}/progreso", ejercicio))
			.andExpect(status().isNotFound());
		mvc.perform(delete("/api/v1/series/{id}", serie)).andExpect(status().isNoContent());

		mvc.perform(get("/api/v1/pesos")).andExpect(jsonPath("$", empty()));
		mvc.perform(get("/api/v1/rutinas")).andExpect(jsonPath("$", empty()));
		mvc.perform(delete("/api/v1/series/{id}", serie)).andExpect(status().isNotFound());
		sincronizar(0, "{}").andExpect(jsonPath("$.cambios.series[0].borrado").value(true));
	}

	@Test
	void unCambioSinConfirmarNoSeSaltaElCursor() throws Exception {
		long antes = cursor(sincronizar(0, "{}"));
		var insertada = new CountDownLatch(1);
		// Otra transacción inserta una comida y tarda en confirmar.
		CompletableFuture<Void> lenta = CompletableFuture.runAsync(() -> transaccion.executeWithoutResult(estado -> {
			jdbc.update("INSERT INTO comidas (usuario_id, nombre, kcal_por_100_gramos, gramos, consumida_en) "
					+ "VALUES (1, 'Lenta', 100, 100, LOCALTIMESTAMP - INTERVAL '1 hour')");
			insertada.countDown();
			esperar(800);
		}));
		assertThat(insertada.await(5, TimeUnit.SECONDS)).isTrue();

		// Esta sincronización guarda un peso (versión mayor): sin el bloqueo, su cursor saltaría la "Lenta".
		sincronizar(antes, "{\"pesos\": [{\"id\": \"" + UUID.randomUUID() + "\", \"kilos\": 70, \"fecha\": \"2026-12-01\", "
				+ "\"modificadoEn\": \"" + hace(1) + "\", \"borrado\": false}]}")
			.andExpect(jsonPath("$.cambios.comidas[0].nombre").value("Lenta"));
		lenta.get(5, TimeUnit.SECONDS);
	}

	@Test
	void losMacrosViajanYPuedenFaltar() throws Exception {
		String conMacros = UUID.randomUUID().toString();
		String sinMacros = UUID.randomUUID().toString();
		sincronizar(0, "{\"comidas\": [" + comida(conMacros, "Yogur", hace(30), hace(20), "20, 50.5, 29.5") + ", "
				+ comida(sinMacros, "Sopa", hace(30), hace(20), false) + "], \"productos\": [{\"codigoBarras\": "
				+ "\"7862127130502\", \"nombre\": \"Avena\", \"kcalPor100Gramos\": 389, \"proteinasPor100Gramos\": "
				+ "16.9, \"carbohidratosPor100Gramos\": null, \"grasasPor100Gramos\": 6.9, \"modificadoEn\": \""
				+ hace(20) + "\"}]}")
			.andExpect(status().isOk());

		String todo = cuerpo(sincronizar(0, "{}"));
		assertThat(JsonPath.<java.util.List<Double>>read(todo, "$.cambios.comidas[?(@.nombre == 'Yogur')].proteinasPor100Gramos"))
			.containsExactly(20.0);
		assertThat(JsonPath.<java.util.List<Double>>read(todo, "$.cambios.comidas[?(@.nombre == 'Yogur')].grasasPor100Gramos"))
			.as("la suma puede llegar justo a 100").containsExactly(29.5);
		assertThat(JsonPath.<java.util.List<Object>>read(todo, "$.cambios.comidas[?(@.nombre == 'Sopa')].proteinasPor100Gramos"))
			.as("si faltan, quedan en null").containsExactly((Object) null);
		mvc.perform(get("/api/v1/alimentos/7862127130502"))
			.andExpect(jsonPath("$.proteinasPor100Gramos").value(16.9))
			.andExpect(jsonPath("$.carbohidratosPor100Gramos").value(org.hamcrest.Matchers.nullValue()))
			.andExpect(jsonPath("$.grasasPor100Gramos").value(6.9));
	}

	@Test
	void unosMacrosImposiblesSeRechazan() throws Exception {
		sincronizar(0, "{\"comidas\": [" + comida(UUID.randomUUID().toString(), "Negativa", hace(30), hace(20), "-1, null, null")
				+ ", " + comida(UUID.randomUUID().toString(), "Demasiado", hace(30), hace(20), "60, 30, 10.5") + "], "
				+ "\"productos\": [{\"codigoBarras\": \"7862127130502\", \"nombre\": \"Aceite\", \"kcalPor100Gramos\": "
				+ "884, \"grasasPor100Gramos\": -0.5, \"modificadoEn\": \"" + hace(20) + "\"}]}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("comidas[0]: Las proteínas por 100 g no pueden ser negativas. "
					+ "comidas[1]: Las proteínas, los carbohidratos y las grasas juntos no pueden pasar de 100 g por "
					+ "cada 100 g. productos[0]: Las grasas por 100 g no pueden ser negativas."));

		sincronizar(0, "{}").andExpect(jsonPath("$.cambios.comidas", empty()));
	}

	@Test
	void losAjustesNoSeInventanYGanaElMasReciente() throws Exception {
		sincronizar(0, "{}").andExpect(jsonPath("$.cambios.ajustes", empty()));

		long cursor = cursor(sincronizar(0, "{\"ajustes\": [" + ajustes(2100, hace(20)) + "]}")
			.andExpect(jsonPath("$.cambios.ajustes", hasSize(1)))
			.andExpect(jsonPath("$.cambios.ajustes[0].metaKcalDiaria").value(2100)));

		// Una petición sin ajustes no los toca ni los vuelve a bajar.
		sincronizar(cursor, "{\"pesos\": []}").andExpect(jsonPath("$.cambios.ajustes", empty()));
		sincronizar(0, "{}").andExpect(jsonPath("$.cambios.ajustes[0].metaKcalDiaria").value(2100));

		// Un cambio más viejo pierde, y la copia de la Mac vuelve a bajar aunque el cursor ya la tuviera.
		sincronizar(cursor, "{\"ajustes\": [" + ajustes(1800, hace(30)) + "]}")
			.andExpect(jsonPath("$.cambios.ajustes", hasSize(1)))
			.andExpect(jsonPath("$.cambios.ajustes[0].metaKcalDiaria").value(2100));

		sincronizar(cursor, "{\"ajustes\": [" + ajustes(1800, hace(5)) + "]}")
			.andExpect(jsonPath("$.cambios.ajustes[0].metaKcalDiaria").value(1800));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ajustes", Integer.class)).isEqualTo(1);

		sincronizar(0, "{\"ajustes\": [" + ajustes(499, hace(1)) + "]}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("ajustes[0]: La meta de kcal diaria debe estar entre 500 y 10000."));
	}

	@Test
	void losObjetivosViajanJuntoConLaMetaYLoQueFaltaQuedaEnNull() throws Exception {
		String diezAnios = java.time.LocalDate.now().minusYears(10).toString();
		sincronizar(0, "{\"ajustes\": [{\"metaKcalDiaria\": 2100, \"objetivoProteinasGramos\": 150, "
				+ "\"objetivoCarbohidratosGramos\": 0, \"objetivoGrasasGramos\": 1000, \"estaturaCm\": 178, "
				+ "\"fechaNacimiento\": \"" + diezAnios + "\", \"sexo\": \"femenino\", \"nivelActividad\": \"muyAlto\", "
				+ "\"objetivoPeso\": \"mantener\", \"modificadoEn\": \"" + hace(20) + "\"}]}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.cambios.ajustes[0].objetivoProteinasGramos").value(150))
			.andExpect(jsonPath("$.cambios.ajustes[0].objetivoCarbohidratosGramos").value(0))
			.andExpect(jsonPath("$.cambios.ajustes[0].objetivoGrasasGramos").value(1000))
			.andExpect(jsonPath("$.cambios.ajustes[0].estaturaCm").value(178))
			.andExpect(jsonPath("$.cambios.ajustes[0].fechaNacimiento").value(diezAnios))
			.andExpect(jsonPath("$.cambios.ajustes[0].sexo").value("femenino"))
			.andExpect(jsonPath("$.cambios.ajustes[0].nivelActividad").value("muyAlto"))
			.andExpect(jsonPath("$.cambios.ajustes[0].objetivoPeso").value("mantener"));

		// Una app que solo conoce la meta manda el registro completo: lo demás pasa a null.
		sincronizar(0, "{\"ajustes\": [" + ajustes(1900, hace(5)) + "]}")
			.andExpect(jsonPath("$.cambios.ajustes[0].metaKcalDiaria").value(1900))
			.andExpect(jsonPath("$.cambios.ajustes[0].objetivoProteinasGramos").value(org.hamcrest.Matchers.nullValue()))
			.andExpect(jsonPath("$.cambios.ajustes[0].fechaNacimiento").value(org.hamcrest.Matchers.nullValue()))
			.andExpect(jsonPath("$.cambios.ajustes[0].sexo").value(org.hamcrest.Matchers.nullValue()));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ajustes WHERE estatura_cm IS NULL AND nivel_actividad IS NULL",
				Integer.class)).isEqualTo(1);
	}

	@Test
	void unosObjetivosImposiblesSeRechazanSinConvertirlos() throws Exception {
		java.time.LocalDate hoy = java.time.LocalDate.now();
		String[] campos = {
			"\"objetivoProteinasGramos\": 1001", "\"objetivoGrasasGramos\": -1", "\"estaturaCm\": 99",
			"\"estaturaCm\": 251", "\"fechaNacimiento\": \"" + hoy.minusYears(10).plusDays(1) + "\"",
			"\"fechaNacimiento\": \"" + hoy.minusYears(101) + "\"", "\"sexo\": \"Masculino\"",
			"\"nivelActividad\": \"muy alto\"", "\"objetivoPeso\": \"perder\"" };
		StringBuilder lista = new StringBuilder();
		for (String campo : campos) {
			lista.append(lista.isEmpty() ? "" : ", ").append("{\"metaKcalDiaria\": 2000, ").append(campo)
				.append(", \"modificadoEn\": \"").append(hace(1)).append("\"}");
		}

		sincronizar(0, "{\"ajustes\": [" + lista + "]}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("ajustes[0]: El objetivo de proteínas debe estar entre 0 y 1000 g. "
					+ "ajustes[1]: El objetivo de grasas debe estar entre 0 y 1000 g. "
					+ "ajustes[2]: La estatura debe estar entre 100 y 250 cm. "
					+ "ajustes[3]: La estatura debe estar entre 100 y 250 cm. "
					+ "ajustes[4]: La fecha de nacimiento debe dar una edad entre 10 y 100 años. "
					+ "ajustes[5]: La fecha de nacimiento debe dar una edad entre 10 y 100 años. "
					+ "ajustes[6]: El sexo debe ser masculino o femenino. "
					+ "ajustes[7]: El nivel de actividad debe ser sedentario, ligero, moderado, alto o muyAlto. "
					+ "ajustes[8]: El objetivo de peso debe ser bajar, mantener o subir."));
		sincronizar(0, "{}").andExpect(jsonPath("$.cambios.ajustes", empty()));
	}

	@Test
	void laPorcionDelProductoViajaYTieneLimites() throws Exception {
		sincronizar(0, "{\"productos\": [" + producto("Avena", hace(20)).replace("\"cantidadEnvase\"",
				"\"porcionGramos\": 40, \"cantidadEnvase\"") + "]}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.cambios.productos[0].porcionGramos").value(40.0));
		sincronizar(0, "{\"productos\": [" + producto("Avena", hace(10)) + "]}")
			.andExpect(jsonPath("$.cambios.productos[0].porcionGramos").value(org.hamcrest.Matchers.nullValue()));

		sincronizar(0, "{\"productos\": [" + producto("Avena", hace(5)).replace("\"cantidadEnvase\"",
				"\"porcionGramos\": 0.05, \"cantidadEnvase\"") + ", " + producto("Avena", hace(5))
					.replace("\"cantidadEnvase\"", "\"porcionGramos\": 5001, \"cantidadEnvase\"") + "]}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("productos[0]: La porción debe estar entre 0,1 y 5000 (g o ml). "
					+ "productos[1]: La porción debe estar entre 0,1 y 5000 (g o ml)."));
	}

	@Test
	void unaComidaPuedeVenirDeUnProductoDelCatalogo() throws Exception {
		String deUnProducto = UUID.randomUUID().toString();
		// El producto llega en la misma petición que la comida: se guarda antes.
		sincronizar(0, "{\"comidas\": [" + conProducto(comida(deUnProducto, "Agua", hace(30), hace(20), false),
				"7862127130502") + ", " + comida(UUID.randomUUID().toString(), "A mano", hace(30), hace(20), false)
				+ "], \"productos\": [" + producto("Agua", hace(20)) + "]}")
			.andExpect(status().isOk());

		String todo = cuerpo(sincronizar(0, "{}"));
		assertThat(JsonPath.<java.util.List<String>>read(todo, "$.cambios.comidas[?(@.nombre == 'Agua')].codigoBarras"))
			.containsExactly("7862127130502");
		assertThat(JsonPath.<java.util.List<Object>>read(todo, "$.cambios.comidas[?(@.nombre == 'A mano')].codigoBarras"))
			.containsExactly((Object) null);

		// Por la ruta anterior, con un producto que ya está en el catálogo.
		mvc.perform(post("/api/v1/comidas").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\": \"Agua\", \"kcalPor100Gramos\": 0, \"gramos\": 500, \"codigoBarras\": \"7862127130502\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.codigoBarras").value("7862127130502"));
	}

	@Test
	void unProductoQueNoExisteRechazaTodo() throws Exception {
		sincronizar(0, "{\"comidas\": [" + comida(UUID.randomUUID().toString(), "Bien", hace(30), hace(20), false) + ", "
				+ conProducto(comida(UUID.randomUUID().toString(), "Mal", hace(30), hace(20), false), "7861234567890")
				+ "], \"pesos\": [{\"id\": \"" + UUID.randomUUID() + "\", \"kilos\": 70, \"fecha\": \"2026-12-01\", "
				+ "\"modificadoEn\": \"" + hace(1) + "\", \"borrado\": false}]}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("comidas[1]: El producto 7861234567890 no existe."));
		sincronizar(0, "{}")
			.andExpect(jsonPath("$.cambios.comidas", empty()))
			.andExpect(jsonPath("$.cambios.pesos", empty()));

		mvc.perform(post("/api/v1/comidas").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\": \"Mal\", \"kcalPor100Gramos\": 1, \"gramos\": 1, \"codigoBarras\": \"7861234567890\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("El producto 7861234567890 no existe."));
		resumenDeHoy().andExpect(jsonPath("$.comidas", empty()));
	}

	@Test
	void laRutinaYLasSeriesCompartenElCatalogo() throws Exception {
		String rutina = UUID.randomUUID().toString();
		sincronizar(0, "{\"rutinas\": [" + rutina(rutina, hace(20), ejercicio(UUID.randomUUID().toString(), "Sentadilla"))
				+ "], \"series\": [" + serie("  SENTADILLA ", 60, hace(25)) + ", " + serie("Dominadas", 0, hace(25)) + "]}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.cambios.series[*].ejercicio")
				.value(org.hamcrest.Matchers.containsInAnyOrder("Sentadilla", "Dominadas")));

		assertThat(jdbc.queryForList("SELECT nombre FROM ejercicios_catalogo ORDER BY nombre", String.class))
			.containsExactly("Dominadas", "Sentadilla");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM series_realizadas s JOIN ejercicios e ON e.catalogo_id = "
				+ "s.catalogo_id", Integer.class)).isEqualTo(1);
		assertThat(jdbc.queryForList("SELECT DISTINCT usuario_id FROM ejercicios_catalogo", Long.class)).containsExactly(1L);

		// Si en la rutina cambia solo la forma de escribirlo, el catálogo la toma y la rutina vuelve igual.
		sincronizar(0, "{\"rutinas\": [" + rutina(rutina, hace(10), ejercicio(UUID.randomUUID().toString(), "SENTADILLA"))
				+ "]}")
			.andExpect(jsonPath("$.cambios.rutinas[0].ejercicios[0].nombre").value("SENTADILLA"));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ejercicios_catalogo", Integer.class)).isEqualTo(2);
	}

	@Test
	void elProgresoSigueDespuesDeBorrarLaRutina() throws Exception {
		long viejo = crearRutinaPorLaRutaAnterior("Piernas", "Sentadilla");
		mvc.perform(post("/api/v1/ejercicios/{id}/series", viejo).contentType(MediaType.APPLICATION_JSON)
				.content("{\"kilos\": 60, \"repeticiones\": 10}"))
			.andExpect(status().isCreated());
		long rutinaVieja = ((Number) JsonPath.read(cuerpo(mvc.perform(get("/api/v1/rutinas"))), "$[0].id")).longValue();
		mvc.perform(delete("/api/v1/rutinas/{id}", rutinaVieja)).andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/ejercicios/{id}/progreso", viejo)).andExpect(status().isNotFound());

		long nuevo = crearRutinaPorLaRutaAnterior("Piernas 2", "  sentadilla ");
		mvc.perform(get("/api/v1/ejercicios/{id}/progreso", nuevo))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.historial[0].series[0].kilos").value(60.0));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ejercicios_catalogo", Integer.class)).isEqualTo(1);
	}

	@Test
	void losMusculosSonDelCatalogoYLosCompartenLasRutinas() throws Exception {
		String piernas = UUID.randomUUID().toString();
		String sentadilla = UUID.randomUUID().toString();
		sincronizar(0, "{\"rutinas\": [" + rutina(piernas, hace(30), conMusculos(ejercicio(sentadilla, "Sentadilla"),
				"[{\"musculo\": \"isquiotibiales\", \"rol\": \"secundario\"}, {\"musculo\": \"cuadriceps\", "
						+ "\"rol\": \"principal\"}, {\"musculo\": \"gluteos\", \"rol\": \"principal\"}]")) + "]}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.cambios.rutinas[0].ejercicios[0].musculos[*].musculo")
				.value(org.hamcrest.Matchers.contains("cuadriceps", "gluteos", "isquiotibiales")));

		// Otra rutina con "sentadilla", de una app anterior que no manda músculos: tiene los mismos.
		String otra = UUID.randomUUID().toString();
		String todo = cuerpo(sincronizar(0, "{\"rutinas\": [" + rutina(otra, hace(25), ejercicio(UUID.randomUUID().toString(),
				"sentadilla")) + "]}"));
		assertThat(JsonPath.<java.util.List<String>>read(todo, "$.cambios.rutinas[?(@.id == '" + otra + "')].ejercicios[0]"
				+ ".musculos[*].musculo")).containsExactly("cuadriceps", "gluteos", "isquiotibiales");
		mvc.perform(get("/api/v1/rutinas"))
			.andExpect(jsonPath("$[0].ejercicios[0].musculos[0].musculo").value("cuadriceps"))
			.andExpect(jsonPath("$[1].ejercicios[0].musculos[0].rol").value("principal"));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ejercicio_musculos", Integer.class)).isEqualTo(3);

		// Sin "musculos" no se tocan; con una lista vacía se quitan; una rutina más vieja no los cambia.
		sincronizar(0, "{\"rutinas\": [" + rutina(piernas, hace(20), ejercicio(sentadilla, "Sentadilla")) + "]}");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ejercicio_musculos", Integer.class)).isEqualTo(3);
		sincronizar(0, "{\"rutinas\": [" + rutina(piernas, hace(40), conMusculos(ejercicio(sentadilla, "Sentadilla"), "[]"))
				+ "]}");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ejercicio_musculos", Integer.class)).isEqualTo(3);
		sincronizar(0, "{\"rutinas\": [" + rutina(piernas, hace(10), conMusculos(ejercicio(sentadilla, "Sentadilla"), "[]"))
				+ "]}")
			.andExpect(jsonPath("$.cambios.rutinas[?(@.id == '" + piernas + "')].ejercicios[0].musculos[*]", empty()));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ejercicio_musculos", Integer.class)).isZero();
	}

	@Test
	void unosMusculosInvalidosRechazanTodo() throws Exception {
		String cuatroPrincipales = "[" + String.join(", ", java.util.stream.Stream.of("pecho", "hombros", "triceps", "abdomen")
			.map(codigo -> "{\"musculo\": \"" + codigo + "\", \"rol\": \"principal\"}").toList()) + "]";
		String nueve = "[" + String.join(", ", java.util.stream.Stream.of("pecho", "hombros", "triceps", "abdomen", "oblicuos",
				"lumbares", "gluteos", "biceps", "dorsales").map(codigo -> "{\"musculo\": \"" + codigo
						+ "\", \"rol\": \"secundario\"}").toList()) + "]";
		sincronizar(0, "{\"rutinas\": [" + rutina(UUID.randomUUID().toString(), hace(5),
				conMusculos(ejercicio(UUID.randomUUID().toString(), "Uno"), "[{\"musculo\": \"cuello\", \"rol\": \"principal\"}]"),
				conMusculos(ejercicio(UUID.randomUUID().toString(), "Dos"), "[{\"musculo\": \"pecho\", \"rol\": \"principal\"}, "
						+ "{\"musculo\": \"pecho\", \"rol\": \"secundario\"}]"),
				conMusculos(ejercicio(UUID.randomUUID().toString(), "Tres"), cuatroPrincipales),
				conMusculos(ejercicio(UUID.randomUUID().toString(), "Cuatro"), nueve),
				conMusculos(ejercicio(UUID.randomUUID().toString(), "Cinco"), "[{\"musculo\": \"pecho\", \"rol\": \"mucho\"}]"))
				+ "]}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail", containsString("rutinas[0].ejercicios[0]: El músculo «cuello» no existe.")))
			.andExpect(jsonPath("$.detail", containsString("rutinas[0].ejercicios[1]: Un ejercicio no puede repetir un músculo.")))
			.andExpect(jsonPath("$.detail", containsString(
					"rutinas[0].ejercicios[2]: Un ejercicio puede tener como máximo 3 músculos principales.")))
			.andExpect(jsonPath("$.detail", containsString("rutinas[0].ejercicios[3]: Un ejercicio puede tener como máximo 8 músculos.")))
			.andExpect(jsonPath("$.detail", containsString(
					"rutinas[0].ejercicios[4]: El rol de un músculo debe ser principal o secundario.")));

		sincronizar(0, "{}").andExpect(jsonPath("$.cambios.rutinas", empty()));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ejercicios_catalogo", Integer.class)).isZero();
	}

	@Test
	void listaLosMusculosPorNombre() throws Exception {
		mvc.perform(get("/api/v1/musculos"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(15)))
			.andExpect(jsonPath("$[0].codigo").value("abdomen"))
			.andExpect(jsonPath("$[*].nombre").value(org.hamcrest.Matchers.contains("Abdomen", "Aductores", "Antebrazos",
					"Bíceps", "Cuádriceps", "Dorsales", "Glúteos", "Hombros", "Isquiotibiales", "Lumbares", "Oblicuos",
					"Pantorrillas", "Pecho", "Trapecio", "Tríceps")))
			.andExpect(jsonPath("$[?(@.codigo == 'gluteos')].vista").value(org.hamcrest.Matchers.contains("espalda")));
	}

	@Test
	void losAjustesTambienSeLeenYGuardanFueraDeLaSincronizacion() throws Exception {
		mvc.perform(get("/api/v1/ajustes"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Todavía no hay ajustes guardados."));

		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/ajustes")
				.contentType(MediaType.APPLICATION_JSON).content(ajustes(2100, hace(20))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.metaKcalDiaria").value(2100))
			.andExpect(jsonPath("$.sexo").value(org.hamcrest.Matchers.nullValue()));
		mvc.perform(get("/api/v1/ajustes")).andExpect(jsonPath("$.metaKcalDiaria").value(2100));
		sincronizar(0, "{}").andExpect(jsonPath("$.cambios.ajustes[0].metaKcalDiaria").value(2100));

		// Misma regla que la sincronización: uno más viejo no gana y se devuelve el que quedó.
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/ajustes")
				.contentType(MediaType.APPLICATION_JSON).content(ajustes(1800, hace(30))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.metaKcalDiaria").value(2100));
		mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/v1/ajustes")
				.contentType(MediaType.APPLICATION_JSON).content(ajustes(499, hace(1))))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("La meta de kcal diaria debe estar entre 500 y 10000."));
		assertThat(jdbc.queryForObject("SELECT count(*) FROM ajustes", Integer.class)).isEqualTo(1);
	}

	// ---------- ayudas ----------

	private ResultActions sincronizar(long desde, String cambios) throws Exception {
		return mvc.perform(post("/api/v1/sincronizacion").contentType(MediaType.APPLICATION_JSON)
				.content("{\"desde\": " + desde + ", \"cambios\": " + cambios + "}"));
	}

	private ResultActions resumenDeHoy() throws Exception {
		return mvc.perform(get("/api/v1/comidas"));
	}

	private long crearRutinaPorLaRutaAnterior(String nombre, String ejercicio) throws Exception {
		String respuesta = cuerpo(mvc.perform(post("/api/v1/rutinas").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\": \"" + nombre + "\", \"ejercicios\": [{\"nombre\": \"" + ejercicio
						+ "\", \"series\": 1, \"repeticiones\": 10}]}")));
		return ((Number) JsonPath.read(respuesta, "$.ejercicios[0].id")).longValue();
	}

	private long idNumericoDelEjercicio(String nombre) throws Exception {
		String rutinas = cuerpo(mvc.perform(get("/api/v1/rutinas")));
		return ((Number) JsonPath.<java.util.List<Object>>read(rutinas,
				"$[0].ejercicios[?(@.nombre == '" + nombre + "')].id").getFirst()).longValue();
	}

	private static long cursor(ResultActions respuesta) throws Exception {
		return ((Number) JsonPath.read(cuerpo(respuesta), "$.cursor")).longValue();
	}

	private static long idDe(ResultActions respuesta) throws Exception {
		return ((Number) JsonPath.read(cuerpo(respuesta), "$.id")).longValue();
	}

	private static String cuerpo(ResultActions respuesta) throws Exception {
		return respuesta.andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
	}

	private static String hace(int minutos) {
		return LocalDateTime.now().minusMinutes(minutos).format(FORMATO);
	}

	private static String comida(String id, String nombre, String consumidaEn, String modificadoEn, boolean borrado) {
		return "{\"id\": \"" + id + "\", \"nombre\": \"" + nombre + "\", \"kcalPor100Gramos\": 50, \"gramos\": 300, "
				+ "\"consumidaEn\": \"" + consumidaEn + "\", \"modificadoEn\": \"" + modificadoEn + "\", \"borrado\": "
				+ borrado + "}";
	}

	/** Una comida con macros: proteínas, carbohidratos y grasas separados por comas (pueden ser null). */
	private static String comida(String id, String nombre, String consumidaEn, String modificadoEn, String macros) {
		String[] valores = macros.split(", ");
		return comida(id, nombre, consumidaEn, modificadoEn, false).replace("\"gramos\"", "\"proteinasPor100Gramos\": "
				+ valores[0] + ", \"carbohidratosPor100Gramos\": " + valores[1] + ", \"grasasPor100Gramos\": "
				+ valores[2] + ", \"gramos\"");
	}

	private static String conProducto(String comida, String codigoBarras) {
		return comida.replace("\"kcalPor100Gramos\"", "\"codigoBarras\": \"" + codigoBarras + "\", \"kcalPor100Gramos\"");
	}

	private static String ajustes(int metaKcalDiaria, String modificadoEn) {
		return "{\"metaKcalDiaria\": " + metaKcalDiaria + ", \"modificadoEn\": \"" + modificadoEn + "\"}";
	}

	private static String producto(String nombre, String modificadoEn) {
		return "{\"codigoBarras\": \"7862127130502\", \"nombre\": \"" + nombre + "\", \"kcalPor100Gramos\": 0, "
				+ "\"cantidadEnvase\": 500, \"modificadoEn\": \"" + modificadoEn + "\"}";
	}

	private static String rutina(String id, String modificadoEn, String... ejercicios) {
		return rutina(id, modificadoEn, false, ejercicios);
	}

	private static String rutina(String id, String modificadoEn, boolean borrado, String... ejercicios) {
		return "{\"id\": \"" + id + "\", \"nombre\": \"Piernas\", \"ejercicios\": [" + String.join(", ", ejercicios)
				+ "], \"modificadoEn\": \"" + modificadoEn + "\", \"borrado\": " + borrado + "}";
	}

	private static String ejercicio(String id, String nombre) {
		return "{\"id\": \"" + id + "\", \"nombre\": \"" + nombre + "\", \"series\": 1, \"repeticiones\": 10}";
	}

	/** Agrega "musculos" (un arreglo JSON) a un ejercicio armado con {@link #ejercicio}. */
	private static String conMusculos(String ejercicio, String musculos) {
		return ejercicio.substring(0, ejercicio.length() - 1) + ", \"musculos\": " + musculos + "}";
	}

	private static String serie(String ejercicio, double kilos, String realizadaEn) {
		return "{\"id\": \"" + UUID.randomUUID() + "\", \"ejercicio\": \"" + ejercicio + "\", \"kilos\": " + kilos
				+ ", \"repeticiones\": 10, \"realizadaEn\": \"" + realizadaEn + "\", \"modificadoEn\": \"" + realizadaEn
				+ "\", \"borrado\": false}";
	}

	private static void esperar(long milisegundos) {
		try {
			Thread.sleep(milisegundos);
		}
		catch (InterruptedException interrumpido) {
			Thread.currentThread().interrupt();
		}
	}
}
