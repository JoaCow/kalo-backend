package ec.kalo.compartido;

/**
 * Los nombres de los datos del token (JWT) que emite el módulo de usuarios y lee el de seguridad. El {@code sub} es
 * el id del usuario; además van su nombre y su rol.
 */
public final class ClaimsDelToken {

	public static final String NOMBRE = "nombre";
	public static final String ROL = "rol";

	private ClaimsDelToken() {
	}
}
