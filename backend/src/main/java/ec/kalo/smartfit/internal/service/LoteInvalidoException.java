package ec.kalo.smartfit.internal.service;

/** El lote entero no sirve (vacío, demasiado grande, mal armado o de una carga que no se puede usar): SOAP Fault. */
public class LoteInvalidoException extends RuntimeException {

	public LoteInvalidoException(String mensaje) {
		super(mensaje);
	}
}
