package ec.kalo.reconocimiento.internal.motor;

/**
 * Un motor no respondió bien (error HTTP, tiempo agotado, JSON inválido…). El mensaje va al log, así que nunca
 * lleva la foto, la respuesta de la IA ni la clave.
 */
public class FalloDelMotor extends RuntimeException {

	/** Si vale la pena repetir la petición (por ejemplo, un 503 "high demand" de Gemini). */
	private final boolean pasajero;

	public FalloDelMotor(String motivo) {
		this(motivo, false);
	}

	public FalloDelMotor(String motivo, boolean pasajero) {
		super(motivo);
		this.pasajero = pasajero;
	}

	public FalloDelMotor(String motivo, Throwable causa) {
		super(motivo, causa);
		this.pasajero = false;
	}

	public boolean esPasajero() {
		return pasajero;
	}
}
