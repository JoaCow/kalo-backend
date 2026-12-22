package ec.kalo.usuarios.internal.dto;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import ec.kalo.usuarios.UsuarioPublico;

/** Lo que entra y sale por HTTP en el módulo de usuarios, y sus reglas. */
public final class UsuariosDtos {

	/** Antes de validar se pasa a minúsculas; se guarda así. */
	public static final String PATRON_NOMBRE = "[a-z0-9._]{3,30}";
	public static final String NOMBRE_INVALIDO = "El nombre de usuario debe tener de 3 a 30 caracteres: letras sin "
			+ "tilde, números, punto o guion bajo.";
	/** BCrypt solo usa los primeros 72 bytes: más que eso sería una contraseña que no se revisa entera. */
	public static final int BYTES_MINIMOS_CONTRASENA = 8;
	public static final int BYTES_MAXIMOS_CONTRASENA = 72;
	public static final String CONTRASENA_INVALIDA = "La contraseña debe tener de " + BYTES_MINIMOS_CONTRASENA + " a "
			+ BYTES_MAXIMOS_CONTRASENA + " bytes (las letras con tilde y los emojis ocupan más de uno).";
	public static final String FALTA_EL_NOMBRE = "Falta el nombre de usuario.";
	public static final String FALTA_LA_CONTRASENA = "Falta la contraseña.";

	private UsuariosDtos() {
	}

	public static String normalizarNombre(String nombreUsuario) {
		return nombreUsuario.strip().toLowerCase(Locale.ROOT);
	}

	public static int bytes(String contrasena) {
		return contrasena.getBytes(StandardCharsets.UTF_8).length;
	}

	/** Para registrarse: valida el nombre y el largo de la contraseña. */
	public record Registro(
			@NotNull(message = FALTA_EL_NOMBRE)
			String nombreUsuario,

			@NotNull(message = FALTA_LA_CONTRASENA)
			String contrasena) {

		@AssertTrue(message = NOMBRE_INVALIDO)
		boolean isNombreValido() {
			return nombreUsuario == null || normalizarNombre(nombreUsuario).matches(PATRON_NOMBRE);
		}

		@AssertTrue(message = CONTRASENA_INVALIDA)
		boolean isContrasenaValida() {
			return contrasena == null
					|| (bytes(contrasena) >= BYTES_MINIMOS_CONTRASENA && bytes(contrasena) <= BYTES_MAXIMOS_CONTRASENA);
		}
	}

	/** Para iniciar sesión: sin reglas de formato, así un error nunca dice qué estuvo mal. */
	public record InicioDeSesion(
			@NotNull(message = FALTA_EL_NOMBRE)
			String nombreUsuario,

			@NotNull(message = FALTA_LA_CONTRASENA)
			String contrasena) {
	}

	/** El token para la cabecera {@code Authorization: Bearer …}, cuándo vence y de quién es. */
	public record Sesion(String token, Instant expiraEn, UsuarioPublico usuario) {
	}

	/** Un usuario en la lista del administrador. */
	public record UsuarioAdministrado(long id, String nombreUsuario, String rol, LocalDateTime creadoEn) {
	}
}
