package ec.kalo.usuarios.internal.service;

/** Usuario o contraseña incorrectos: 401, con el mismo mensaje exista o no el usuario. */
public class CredencialesInvalidasException extends RuntimeException {

	public static final String MENSAJE = "Usuario o contraseña incorrectos.";

	public CredencialesInvalidasException() {
		super(MENSAJE);
	}
}
