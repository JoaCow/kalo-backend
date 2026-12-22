package ec.kalo.usuarios.internal.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Frena a quien adivina contraseñas: con {@value #FALLOS_PERMITIDOS} inicios de sesión fallidos en 15 minutos (por
 * usuario o por IP), los siguientes reciben 429 hasta que pasa el tiempo. Vive en memoria: se olvida al reiniciar.
 */
@Component
class LimiteDeIntentos {

	static final int FALLOS_PERMITIDOS = 5;
	static final Duration VENTANA = Duration.ofMinutes(15);

	private final Map<String, Deque<Instant>> fallos = new ConcurrentHashMap<>();
	private final Clock reloj;

	LimiteDeIntentos() {
		this(Clock.systemUTC());
	}

	/** Para los tests, con un reloj que se puede adelantar. */
	LimiteDeIntentos(Clock reloj) {
		this.reloj = reloj;
	}

	boolean bloqueado(String... claves) {
		for (String clave : claves) {
			Deque<Instant> recientes = fallos.computeIfPresent(clave, (k, momentos) -> sinViejos(momentos));
			if (recientes != null && recientes.size() >= FALLOS_PERMITIDOS) {
				return true;
			}
		}
		return false;
	}

	void registrarFallo(String... claves) {
		for (String clave : claves) {
			fallos.compute(clave, (k, momentos) -> {
				Deque<Instant> lista = momentos == null ? new ArrayDeque<>() : sinViejos(momentos);
				lista.addLast(reloj.instant());
				return lista;
			});
		}
	}

	void olvidar(String clave) {
		fallos.remove(clave);
	}

	/** Quita los fallos de hace más de 15 minutos; si no queda ninguno, la clave desaparece del mapa. */
	private Deque<Instant> sinViejos(Deque<Instant> momentos) {
		Instant limite = reloj.instant().minus(VENTANA);
		while (!momentos.isEmpty() && momentos.peekFirst().isBefore(limite)) {
			momentos.removeFirst();
		}
		return momentos.isEmpty() ? null : momentos;
	}
}
