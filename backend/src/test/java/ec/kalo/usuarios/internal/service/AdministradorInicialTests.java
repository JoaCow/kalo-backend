package ec.kalo.usuarios.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.DriverManager;
import java.sql.SQLException;

import ec.kalo.TokensDePrueba;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/**
 * El administrador inicial sobre {@code kalo_tests}. Cada test corre en una transacción que se deshace al final, así
 * el usuario 1 de la base de pruebas queda como estaba.
 */
@SpringBootTest(properties = { "spring.datasource.url=jdbc:postgresql://localhost:5432/kalo_tests",
		"KALO_JWT_SECRETO=" + TokensDePrueba.SECRETO })
@Transactional
class AdministradorInicialTests {

	@Autowired
	private AdministradorInicial administrador;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private PasswordEncoder contrasenas;

	/** Para escribir en la base lo que JPA tiene pendiente, antes de leerlo con SQL dentro de la misma transacción. */
	@Autowired
	private EntityManager jpa;

	@BeforeAll
	static void hayBaseDePruebas() {
		try (var conexion = DriverManager.getConnection("jdbc:postgresql://localhost:5432/kalo_tests",
				System.getenv("USER"), "")) {
			assumeTrue(conexion.isValid(2));
		}
		catch (SQLException noHay) {
			assumeTrue(false, "Se omite: falta PostgreSQL con la base kalo_tests (createdb kalo_tests).");
		}
	}

	/** El usuario 1 como antes del login: "principal", sin contraseña y con datos propios. */
	@BeforeEach
	void principalSinContrasenaYConDatos() {
		jdbc.update("UPDATE usuarios SET nombre_usuario = 'principal', password_hash = NULL WHERE id = 1");
		jdbc.update("INSERT INTO registros_peso (usuario_id, kilos, fecha) VALUES (1, 72.5, '2026-12-10')");
	}

	@Test
	void elUsuarioPrincipalPasaASerElAdministradorConSusDatos() {
		long pesosAntes = jdbc.queryForObject("SELECT count(*) FROM registros_peso WHERE usuario_id = 1", Long.class);

		assertThat(administrador.crearSiFalta("  Joaquin.Admin ", "clave-segura-123")).isTrue();
		jpa.flush();

		assertThat(jdbc.queryForObject("SELECT nombre_usuario || ' ' || rol FROM usuarios WHERE id = 1", String.class))
			.isEqualTo("joaquin.admin ADMIN");
		String hash = jdbc.queryForObject("SELECT password_hash FROM usuarios WHERE id = 1", String.class);
		assertThat(hash).startsWith("$2").doesNotContain("clave-segura-123");
		assertThat(contrasenas.matches("clave-segura-123", hash)).isTrue();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM registros_peso WHERE usuario_id = 1", Long.class))
			.as("conserva sus datos").isEqualTo(pesosAntes);
	}

	@Test
	void siYaTieneContrasenaNoSeToca() {
		administrador.crearSiFalta("joaquin", "clave-segura-123");
		jpa.flush();
		String hash = jdbc.queryForObject("SELECT password_hash FROM usuarios WHERE id = 1", String.class);

		assertThat(administrador.crearSiFalta("otro_nombre", "otra-clave-456")).isFalse();
		jpa.flush();

		assertThat(jdbc.queryForObject("SELECT nombre_usuario FROM usuarios WHERE id = 1", String.class)).isEqualTo("joaquin");
		assertThat(jdbc.queryForObject("SELECT password_hash FROM usuarios WHERE id = 1", String.class)).isEqualTo(hash);
	}

	@Test
	void unNombreOUnaClaveInvalidosNoArrancanYNoMuestranLaClave() {
		assertThatThrownBy(() -> administrador.crearSiFalta("jo", "clave-segura-123"))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("KALO_ADMIN_USUARIO");
		assertThatThrownBy(() -> administrador.crearSiFalta("joaquin", "corta"))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("KALO_ADMIN_CLAVE")
			.hasMessageNotContaining("corta");
		assertThat(jdbc.queryForObject("SELECT password_hash IS NULL FROM usuarios WHERE id = 1", Boolean.class)).isTrue();
	}
}
