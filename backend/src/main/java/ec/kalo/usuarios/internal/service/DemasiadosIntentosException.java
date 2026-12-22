package ec.kalo.usuarios.internal.service;

/** Demasiados inicios de sesión fallidos seguidos: 429. */
public class DemasiadosIntentosException extends RuntimeException {

	public static final String MENSAJE = "Demasiados intentos fallidos. Espera unos minutos e intenta otra vez.";

	public DemasiadosIntentosException() {
		super(MENSAJE);
	}
}
