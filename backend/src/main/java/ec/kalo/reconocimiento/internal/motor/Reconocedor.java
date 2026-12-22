package ec.kalo.reconocimiento.internal.motor;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Un motor de IA que reconoce la comida de una foto. Hay dos: Gemini (principal) y Apple (respaldo, en la Mac). */
public interface Reconocedor {

	/** "gemini" o "apple": va tal cual en la respuesta y en el log. */
	String fuente();

	/** Si se puede usar (por ejemplo, Gemini necesita su clave). */
	boolean disponible();

	/**
	 * Empieza a reconocer sin bloquear. Pasado {@code limite}, el motor deja de esperar y libera lo que usa. El
	 * resultado falla con {@link FalloDelMotor} si el motor no respondió bien.
	 */
	CompletableFuture<PlatoIa> reconocer(byte[] foto, Duration limite);
}
