package ec.kalo.rutinas.internal.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

import ec.kalo.rutinas.MusculoSincronizado;

/**
 * Límites de rutinas, ejercicios y series. Los de kilos son texto porque {@code @DecimalMax} solo acepta
 * constantes de tipo String. Deben coincidir con schema.sql.
 */
public final class ReglasRutina {

	public static final int LONGITUD_MAXIMA_NOMBRE = 100;
	public static final int EJERCICIOS_MAXIMOS = 20;
	public static final int SERIES_MAXIMAS = 20;
	public static final int REPETICIONES_MAXIMAS = 100;
	public static final String KILOS_MAXIMOS = "500";
	public static final int MUSCULOS_MAXIMOS = 8;
	public static final int MUSCULOS_PRINCIPALES_MAXIMOS = 3;
	public static final String ROLES_MUSCULO = "principal|secundario";

	private ReglasRutina() {
	}

	/** Nombre para comparar ejercicios: sin distinguir mayúsculas ni espacios sobrantes. */
	public static String normalizar(String nombre) {
		return nombre.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}

	/** Si un ejercicio no repite músculos. Una lista que falta ({@code null}) o sus elementos vacíos no cuentan. */
	public static boolean sinMusculosRepetidos(List<MusculoSincronizado> musculos) {
		if (musculos == null) {
			return true;
		}
		List<String> codigos = musculos.stream().filter(Objects::nonNull).map(MusculoSincronizado::musculo).toList();
		return codigos.stream().distinct().count() == codigos.size();
	}

	/** Si un ejercicio tiene como máximo {@value #MUSCULOS_PRINCIPALES_MAXIMOS} músculos principales. */
	public static boolean principalesPermitidos(List<MusculoSincronizado> musculos) {
		return musculos == null || musculos.stream().filter(Objects::nonNull).filter(MusculoSincronizado::esPrincipal)
			.count() <= MUSCULOS_PRINCIPALES_MAXIMOS;
	}

	/** Si dos ejercicios de una rutina se llaman igual al normalizarlos. Los nombres que faltan se ignoran. */
	public static boolean sinNombresRepetidos(Stream<String> nombres) {
		var vistos = new HashSet<String>();
		return nombres.filter(Objects::nonNull).map(ReglasRutina::normalizar).allMatch(vistos::add);
	}
}
