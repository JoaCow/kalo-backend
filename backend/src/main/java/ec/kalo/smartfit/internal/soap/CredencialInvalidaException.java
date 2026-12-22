package ec.kalo.smartfit.internal.soap;

/** Falta la credencial o no es correcta: SOAP Fault (Client). */
class CredencialInvalidaException extends RuntimeException {

	CredencialInvalidaException(String mensaje) {
		super(mensaje);
	}
}
