package ec.kalo.rutinas.internal.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import ec.kalo.rutinas.MusculoSincronizado;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/** Lo que entra y sale por HTTP en el módulo de rutinas (las entidades nunca salen directo). */
public final class RutinasDtos {

	/** Los usan también los registros de la sincronización, para que las dos entradas validen igual. */
	public static final String NOMBRE_RUTINA_VACIO = "Escribe el nombre de la rutina.";
	public static final String NOMBRE_RUTINA_LARGO = "El nombre de la rutina puede tener como máximo "
			+ ReglasRutina.LONGITUD_MAXIMA_NOMBRE + " caracteres.";
	public static final String SIN_EJERCICIOS = "Agrega al menos un ejercicio.";
	public static final String DEMASIADOS_EJERCICIOS = "Una rutina puede tener como máximo " + ReglasRutina.EJERCICIOS_MAXIMOS
			+ " ejercicios.";
	public static final String EJERCICIO_VACIO = "Hay un ejercicio vacío.";
	public static final String NOMBRES_REPETIDOS = "La rutina tiene ejercicios con el mismo nombre.";
	public static final String NOMBRE_EJERCICIO_VACIO = "Escribe el nombre del ejercicio.";
	public static final String NOMBRE_EJERCICIO_LARGO = "El nombre del ejercicio puede tener como máximo "
			+ ReglasRutina.LONGITUD_MAXIMA_NOMBRE + " caracteres.";
	public static final String FALTAN_SERIES = "Faltan las series.";
	public static final String SERIES_FUERA_DE_RANGO = "Las series deben estar entre 1 y " + ReglasRutina.SERIES_MAXIMAS + ".";
	public static final String FALTAN_REPETICIONES = "Faltan las repeticiones.";
	public static final String REPETICIONES_FUERA_DE_RANGO = "Las repeticiones deben estar entre 1 y "
			+ ReglasRutina.REPETICIONES_MAXIMAS + ".";
	public static final String FALTAN_KILOS = "Faltan los kilos.";
	public static final String KILOS_FUERA_DE_RANGO = "Los kilos deben estar entre 0 y " + ReglasRutina.KILOS_MAXIMOS + ".";
	public static final String SERIE_EN_EL_FUTURO = "La serie no puede estar en el futuro.";
	public static final String FALTA_EL_MUSCULO = "Falta el código del músculo.";
	public static final String ROL_INVALIDO = "El rol de un músculo debe ser principal o secundario.";
	public static final String MUSCULO_VACIO = "Hay un músculo vacío.";
	public static final String DEMASIADOS_MUSCULOS = "Un ejercicio puede tener como máximo " + ReglasRutina.MUSCULOS_MAXIMOS
			+ " músculos.";
	public static final String MUSCULOS_REPETIDOS = "Un ejercicio no puede repetir un músculo.";
	public static final String DEMASIADOS_PRINCIPALES = "Un ejercicio puede tener como máximo "
			+ ReglasRutina.MUSCULOS_PRINCIPALES_MAXIMOS + " músculos principales.";

	private RutinasDtos() {
	}

	public record NuevaRutina(
			@NotBlank(message = NOMBRE_RUTINA_VACIO)
			@Size(max = ReglasRutina.LONGITUD_MAXIMA_NOMBRE, message = NOMBRE_RUTINA_LARGO)
			String nombre,

			@NotEmpty(message = SIN_EJERCICIOS)
			@Size(max = ReglasRutina.EJERCICIOS_MAXIMOS, message = DEMASIADOS_EJERCICIOS)
			List<@NotNull(message = EJERCICIO_VACIO) @Valid NuevoEjercicio> ejercicios) {

		/** Los datos que faltan los informan las demás validaciones; aquí solo se buscan nombres repetidos. */
		@AssertTrue(message = NOMBRES_REPETIDOS)
		boolean isSinNombresRepetidos() {
			return ejercicios == null || ReglasRutina.sinNombresRepetidos(
					ejercicios.stream().filter(Objects::nonNull).map(NuevoEjercicio::nombre));
		}
	}

	public record NuevoEjercicio(
			@NotBlank(message = NOMBRE_EJERCICIO_VACIO)
			@Size(max = ReglasRutina.LONGITUD_MAXIMA_NOMBRE, message = NOMBRE_EJERCICIO_LARGO)
			String nombre,

			@NotNull(message = FALTAN_SERIES)
			@Min(value = 1, message = SERIES_FUERA_DE_RANGO)
			@Max(value = ReglasRutina.SERIES_MAXIMAS, message = SERIES_FUERA_DE_RANGO)
			Integer series,

			@NotNull(message = FALTAN_REPETICIONES)
			@Min(value = 1, message = REPETICIONES_FUERA_DE_RANGO)
			@Max(value = ReglasRutina.REPETICIONES_MAXIMAS, message = REPETICIONES_FUERA_DE_RANGO)
			Integer repeticiones,

			/** Opcional: si viene, reemplaza los músculos del ejercicio del catálogo; si no, no se tocan. */
			@Size(max = ReglasRutina.MUSCULOS_MAXIMOS, message = DEMASIADOS_MUSCULOS)
			List<@NotNull(message = MUSCULO_VACIO) @Valid MusculoSincronizado> musculos) {

		@AssertTrue(message = MUSCULOS_REPETIDOS)
		boolean isSinMusculosRepetidos() {
			return ReglasRutina.sinMusculosRepetidos(musculos);
		}

		@AssertTrue(message = DEMASIADOS_PRINCIPALES)
		boolean isComoMaximoTresPrincipales() {
			return ReglasRutina.principalesPermitidos(musculos);
		}
	}

	/** Datos para anotar una serie. Si no viene {@code realizadaEn}, se usa la hora actual. */
	public record NuevaSerie(
			@NotNull(message = FALTAN_KILOS)
			@DecimalMin(value = "0", message = KILOS_FUERA_DE_RANGO)
			@DecimalMax(value = ReglasRutina.KILOS_MAXIMOS, message = KILOS_FUERA_DE_RANGO)
			Double kilos,

			@NotNull(message = FALTAN_REPETICIONES)
			@Min(value = 1, message = REPETICIONES_FUERA_DE_RANGO)
			@Max(value = ReglasRutina.REPETICIONES_MAXIMAS, message = REPETICIONES_FUERA_DE_RANGO)
			Integer repeticiones,

			@PastOrPresent(message = SERIE_EN_EL_FUTURO)
			LocalDateTime realizadaEn) {
	}

	public record RutinaRespuesta(Long id, String nombre, List<EjercicioRespuesta> ejercicios) {
	}

	public record EjercicioRespuesta(Long id, String nombre, int series, int repeticiones,
			List<MusculoSincronizado> musculos) {
	}

	/** Un músculo del catálogo, para {@code GET /musculos}. */
	public record MusculoRespuesta(String codigo, String nombre, String vista) {
	}

	public record SerieRespuesta(Long id, double kilos, int repeticiones, LocalDateTime realizadaEn) {
	}

	public record ProgresoRespuesta(String ejercicio, Sugerencia sugerencia, List<DiaRespuesta> historial) {
	}

	/** {@code kilos} es {@code null} si todavía no hay historial. */
	public record Sugerencia(Double kilos, String mensaje) {
	}

	public record DiaRespuesta(LocalDate fecha, double mejorKilos, List<SerieRespuesta> series) {
	}
}
