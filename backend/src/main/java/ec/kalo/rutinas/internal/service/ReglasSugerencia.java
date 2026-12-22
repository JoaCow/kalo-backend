package ec.kalo.rutinas.internal.service;

import java.util.List;
import java.util.OptionalDouble;

import ec.kalo.rutinas.internal.dto.RutinasDtos.Sugerencia;
import ec.kalo.rutinas.internal.entity.Ejercicio;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import ec.kalo.rutinas.internal.entity.SerieRealizada;

/** Qué peso conviene usar la próxima vez, según el último día en que se hizo el ejercicio. */
final class ReglasSugerencia {

	private static final double AUMENTO_KILOS = 2.5;
	private static final double KILOS_MAXIMOS = Double.parseDouble(ReglasRutina.KILOS_MAXIMOS);

	private ReglasSugerencia() {
	}

	/** @param seriesDelUltimoDia las del día más reciente con series anotadas; vacía si no hay historial */
	static Sugerencia sugerir(Ejercicio ejercicio, List<SerieRealizada> seriesDelUltimoDia) {
		if (seriesDelUltimoDia.isEmpty()) {
			return new Sugerencia(null, "Empieza con un peso que puedas controlar bien en todas las repeticiones.");
		}
		OptionalDouble kilosCompletados = mayorPesoCompletado(ejercicio, seriesDelUltimoDia);
		if (kilosCompletados.isEmpty()) {
			return new Sugerencia(mejorKilos(seriesDelUltimoDia), "Repite el mismo peso hasta completar todas las series y repeticiones.");
		}
		double kilos = kilosCompletados.getAsDouble();
		if (kilos == 0) {
			return new Sugerencia(0.0, "¡Objetivo completado! Intenta una repetición más en cada serie.");
		}
		if (kilos >= KILOS_MAXIMOS) {
			return new Sugerencia(KILOS_MAXIMOS, "¡Objetivo completado! Ya estás en el peso máximo.");
		}
		return new Sugerencia(Math.min(kilos + AUMENTO_KILOS, KILOS_MAXIMOS),
				"¡Objetivo completado! Prueba con un poco más de peso.");
	}

	/** El mayor peso levantado en una lista de series que no está vacía. */
	static double mejorKilos(List<SerieRealizada> series) {
		return series.stream().mapToDouble(SerieRealizada::getKilos).max().orElseThrow();
	}

	/** El mayor peso con el que se completó el objetivo; vacío si no se completó con ninguno. */
	private static OptionalDouble mayorPesoCompletado(Ejercicio ejercicio, List<SerieRealizada> series) {
		return series.stream()
			.mapToDouble(SerieRealizada::getKilos)
			.filter(kilos -> completoElObjetivo(ejercicio, series, kilos))
			.max();
	}

	private static boolean completoElObjetivo(Ejercicio ejercicio, List<SerieRealizada> series, double kilos) {
		long seriesCompletas = series.stream()
			.filter(serie -> serie.getKilos() == kilos && serie.getRepeticiones() >= ejercicio.getRepeticiones())
			.count();
		return seriesCompletas >= ejercicio.getSeries();
	}
}
