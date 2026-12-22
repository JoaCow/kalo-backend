package ec.kalo.reconocimiento.internal.motor;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Varias tareas a la vez: gana la primera que termina bien. Al terminar la carrera (o si alguien la cancela) se
 * cancelan las demás. Si fallan todas, falla con el error de la última.
 */
final class Carrera {

	/** El valor de la tarea que ganó y su posición en la lista. */
	record Ganador<T>(int posicion, T valor) {
	}

	private Carrera() {
	}

	static <T> CompletableFuture<Ganador<T>> primeraValida(List<CompletableFuture<T>> tareas) {
		if (tareas.isEmpty()) {
			throw new IllegalArgumentException("Una carrera necesita al menos una tarea.");
		}
		var resultado = new CompletableFuture<Ganador<T>>();
		var fallidas = new AtomicInteger();
		for (int i = 0; i < tareas.size(); i++) {
			int posicion = i;
			tareas.get(i).whenComplete((valor, error) -> {
				if (error == null) {
					resultado.complete(new Ganador<>(posicion, valor));
				}
				else if (fallidas.incrementAndGet() == tareas.size()) {
					resultado.completeExceptionally(desenvolver(error));
				}
			});
		}
		resultado.whenComplete((ganador, error) -> tareas.forEach(tarea -> tarea.cancel(true)));
		return resultado;
	}

	/** Los {@code CompletableFuture} dependientes envuelven el error real en una {@link CompletionException}. */
	static Throwable desenvolver(Throwable error) {
		return error instanceof CompletionException envuelto && envuelto.getCause() != null ? envuelto.getCause()
				: error;
	}
}
