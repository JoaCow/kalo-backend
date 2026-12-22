package ec.kalo.reconocimiento.internal.service;

/** La IA respondió, pero no quedó ningún alimento válido: 422. */
public class ComidaNoReconocidaException extends RuntimeException {

	static final String MENSAJE = "No se reconoció comida en la foto.";

	public ComidaNoReconocidaException() {
		super(MENSAJE);
	}
}
