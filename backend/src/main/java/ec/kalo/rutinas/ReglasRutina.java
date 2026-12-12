package ec.kalo.rutinas;

import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Límites de rutinas, ejercicios y series. Los de kilos son texto porque {@code @DecimalMax} solo acepta
 * constantes de tipo String. Deben coincidir con schema.sql.
 */
final class ReglasRutina {

	static final int LONGITUD_MAXIMA_NOMBRE = 100;
	static final int EJERCICIOS_MAXIMOS = 20;
	static final int SERIES_MAXIMAS = 20;
	static final int REPETICIONES_MAXIMAS = 100;
	static final String KILOS_MAXIMOS = "500";

	private ReglasRutina() {
	}

	/** Nombre para comparar ejercicios: sin distinguir mayúsculas ni espacios sobrantes. */
	static String normalizar(String nombre) {
		return nombre.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}

	/** Si dos ejercicios de una rutina se llaman igual al normalizarlos. Los nombres que faltan se ignoran. */
	static boolean sinNombresRepetidos(Stream<String> nombres) {
		var vistos = new HashSet<String>();
		return nombres.filter(Objects::nonNull).map(ReglasRutina::normalizar).allMatch(vistos::add);
	}
}
