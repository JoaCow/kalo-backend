package ec.kalo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

/**
 * Prueba schema.sql como lo corre Spring al arrancar (ScriptUtils), en una base desechable: sobre una base con los
 * datos del 2026-12-11 y sobre una vacía, dos veces cada una. Si no hay PostgreSQL, se omite.
 */
class MigracionTests {

	private static final String SERVIDOR = "jdbc:postgresql://localhost:5432/";
	private static final String BASE = "kalo_tests_migracion";
	private static final List<String> TABLAS_DEL_USUARIO = List.of("comidas", "registros_peso", "rutinas",
			"series_realizadas", "productos_propios", "ajustes", "ejercicios_catalogo");

	private Connection conexion;
	private JdbcTemplate jdbc;

	@BeforeEach
	void crearBaseVacia() throws SQLException {
		try (Connection servidor = conectar("postgres")) {
			servidor.createStatement().execute("DROP DATABASE IF EXISTS " + BASE);
			servidor.createStatement().execute("CREATE DATABASE " + BASE);
		}
		catch (SQLException noHay) {
			assumeTrue(false, "Se omite: falta PostgreSQL local con permiso para crear bases.");
		}
		conexion = conectar(BASE);
		jdbc = new JdbcTemplate(new SingleConnectionDataSource(conexion, true));
	}

	@AfterEach
	void borrarBase() throws SQLException {
		if (conexion != null) {
			conexion.close();
			try (Connection servidor = conectar("postgres")) {
				servidor.createStatement().execute("DROP DATABASE IF EXISTS " + BASE);
			}
		}
	}

	@Test
	void migraUnaBaseConDatosSinPerderNada() {
		ejecutar("migracion/esquema-2026-12-11.sql");
		ejecutar("migracion/datos-2026-12-11.sql");

		ejecutar("schema.sql");
		String semilla = semillaDeMusculos();
		ejecutar("schema.sql");

		assertThat(semillaDeMusculos()).as("la semilla queda igual al repetirla").isEqualTo(semilla).contains("pecho:Pecho:frente");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM musculos", Integer.class)).isEqualTo(15);
		assertThat(jdbc.queryForList("SELECT id || ' ' || nombre_usuario || ' ' || rol FROM usuarios", String.class))
			.containsExactly("1 principal ADMIN");
		for (String tabla : TABLAS_DEL_USUARIO) {
			assertThat(jdbc.queryForList("SELECT DISTINCT usuario_id FROM " + tabla, Long.class)).as(tabla)
				.containsExactly(1L);
			assertThat(obligatoria(tabla, "usuario_id")).as(tabla).isTrue();
		}
		assertThat(jdbc.queryForObject("SELECT count(*) FROM comidas WHERE nombre = 'Arroz' AND gramos = 150", Integer.class))
			.isEqualTo(1);

		// Cada nombre queda una sola vez; gana la forma de la rutina, y las series apuntan a la misma entrada.
		assertThat(jdbc.queryForList("SELECT nombre FROM ejercicios_catalogo ORDER BY nombre", String.class))
			.containsExactly("Dominadas", "Press  Banca", "Sentadilla");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM series_realizadas s JOIN ejercicios e ON e.catalogo_id = "
				+ "s.catalogo_id", Integer.class)).as("las dos series de sentadilla, con el ejercicio de la rutina").isEqualTo(2);
		assertThat(existe("ejercicios", "nombre")).isFalse();
		assertThat(existe("series_realizadas", "ejercicio")).isFalse();
		assertThat(existe("series_realizadas", "ejercicio_nombre")).isFalse();

		assertThat(jdbc.queryForObject("SELECT id FROM ajustes", Integer.class)).as("conserva el id 1").isEqualTo(1);
		quedaListaParaOtroUsuario();
	}

	/** Del 2026-12-20 (código de barras como clave del catálogo propio) al catálogo por usuario, sin perder nada. */
	@Test
	void migraElCatalogoPropioAUnoPorUsuarioSinPerderDatos() {
		ejecutar("migracion/esquema-2026-12-20.sql");
		ejecutar("migracion/datos-2026-12-20.sql");

		ejecutar("schema.sql");
		ejecutar("schema.sql");

		assertThat(jdbc.queryForList("SELECT codigo_barras || ' ' || nombre || ' ' || usuario_id FROM productos_propios "
				+ "ORDER BY codigo_barras", String.class))
			.containsExactly("7861000000017 Avena 1", "7861000000024 Agua 1");
		assertThat(obligatoria("productos_propios", "id")).isTrue();
		assertThat(jdbc.queryForObject("SELECT count(DISTINCT id) FROM productos_propios", Integer.class)).isEqualTo(2);
		assertThat(jdbc.queryForObject("SELECT codigo_barras FROM comidas WHERE nombre = 'Avena con leche'", String.class))
			.isEqualTo("7861000000017");
		assertThat(jdbc.queryForObject("SELECT porcion_gramos FROM productos_propios WHERE codigo_barras = '7861000000017'",
				Double.class)).isEqualTo(40.0);

		// Otro usuario puede tener el mismo código, pero sus comidas solo apuntan a sus propios productos.
		long otro = jdbc.queryForObject("INSERT INTO usuarios (nombre_usuario, rol, creado_en) "
				+ "VALUES ('otro', 'USUARIO', LOCALTIMESTAMP) RETURNING id", Long.class);
		jdbc.update("INSERT INTO productos_propios (usuario_id, codigo_barras, nombre, kcal_por_100_gramos) "
				+ "VALUES (?, '7861000000017', 'Avena del otro', 380)", otro);
		assertThat(fallaAlInsertar("INSERT INTO productos_propios (usuario_id, codigo_barras, nombre, kcal_por_100_gramos) "
				+ "VALUES (" + otro + ", '7861000000017', 'Repetido', 1)")).as("un código por usuario").isTrue();
		assertThat(fallaAlInsertar("INSERT INTO comidas (usuario_id, nombre, kcal_por_100_gramos, gramos, consumida_en, "
				+ "codigo_barras) VALUES (" + otro + ", 'X', 1, 1, LOCALTIMESTAMP, '7861000000024')"))
			.as("el producto 7861000000024 es del usuario 1").isTrue();
		jdbc.update("INSERT INTO comidas (usuario_id, nombre, kcal_por_100_gramos, gramos, consumida_en, codigo_barras) "
				+ "VALUES (?, 'Avena', 380, 40, LOCALTIMESTAMP, '7861000000017')", otro);
	}

	@Test
	void creaTodoEnUnaBaseVacia() {
		ejecutar("schema.sql");
		String semilla = semillaDeMusculos();
		ejecutar("schema.sql");

		assertThat(semillaDeMusculos()).as("la semilla queda igual al repetirla").isEqualTo(semilla);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM musculos", Integer.class)).isEqualTo(15);
		assertThat(existe("ejercicio_musculos", "rol")).isTrue();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM usuarios", Integer.class)).isEqualTo(1);
		for (String tabla : TABLAS_DEL_USUARIO) {
			assertThat(obligatoria(tabla, "usuario_id")).as(tabla).isTrue();
		}
		assertThat(obligatoria("ejercicios", "catalogo_id")).isTrue();
		assertThat(obligatoria("series_realizadas", "catalogo_id")).isTrue();
		assertThat(existe("comidas", "codigo_barras")).isTrue();
		assertThat(existe("ejercicios", "nombre")).isFalse();
		quedaListaParaOtroUsuario();
	}

	/** Un segundo usuario recibe el id 2, puede tener sus propios ajustes y no puede tener dos. */
	private void quedaListaParaOtroUsuario() {
		long otro = jdbc.queryForObject("INSERT INTO usuarios (nombre_usuario, rol, creado_en) "
				+ "VALUES ('otro', 'USUARIO', LOCALTIMESTAMP) RETURNING id", Long.class);
		assertThat(otro).isEqualTo(2);
		jdbc.update("INSERT INTO ajustes (usuario_id, meta_kcal_diaria, modificado_en) VALUES (?, 1800, LOCALTIMESTAMP)", otro);
		assertThat(fallaAlInsertar("INSERT INTO ajustes (usuario_id, meta_kcal_diaria, modificado_en) VALUES (" + otro
				+ ", 1900, LOCALTIMESTAMP)")).as("un registro de ajustes por usuario").isTrue();
		assertThat(fallaAlInsertar("INSERT INTO comidas (usuario_id, nombre, kcal_por_100_gramos, gramos, consumida_en, "
				+ "codigo_barras) VALUES (1, 'X', 1, 1, LOCALTIMESTAMP, '0000000000000')")).as("producto inexistente").isTrue();
		assertThat(fallaAlInsertar("INSERT INTO registros_peso (kilos, fecha) VALUES (70, CURRENT_DATE)"))
			.as("sin usuario_id no hay valor por defecto").isTrue();
	}

	/** Cada músculo con su id, código, nombre y vista: si la semilla duplicara o cambiara algo, cambiaría esto. */
	private String semillaDeMusculos() {
		return jdbc.queryForObject("SELECT string_agg(id || ':' || codigo || ':' || nombre || ':' || vista, ',' ORDER BY id) "
				+ "FROM musculos", String.class);
	}

	private void ejecutar(String script) {
		ScriptUtils.executeSqlScript(conexion, new ClassPathResource(script));
	}

	private boolean existe(String tabla, String columna) {
		return jdbc.queryForObject("SELECT count(*) FROM information_schema.columns WHERE table_name = ? AND column_name = ?",
				Integer.class, tabla, columna) == 1;
	}

	private boolean obligatoria(String tabla, String columna) {
		return "NO".equals(jdbc.queryForObject("SELECT is_nullable FROM information_schema.columns WHERE table_name = ? "
				+ "AND column_name = ?", String.class, tabla, columna));
	}

	private boolean fallaAlInsertar(String sql) {
		try {
			jdbc.update(sql);
			return false;
		}
		catch (RuntimeException rechazado) {
			return true;
		}
	}

	private static Connection conectar(String base) throws SQLException {
		return DriverManager.getConnection(SERVIDOR + base, System.getenv("USER"), "");
	}
}
