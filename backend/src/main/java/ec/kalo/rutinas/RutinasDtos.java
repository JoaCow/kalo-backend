package ec.kalo.rutinas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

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
final class RutinasDtos {

	/** Los usan también los registros de la sincronización, para que las dos entradas validen igual. */
	static final String NOMBRE_RUTINA_VACIO = "Escribe el nombre de la rutina.";
	static final String NOMBRE_RUTINA_LARGO = "El nombre de la rutina puede tener como máximo "
			+ ReglasRutina.LONGITUD_MAXIMA_NOMBRE + " caracteres.";
	static final String SIN_EJERCICIOS = "Agrega al menos un ejercicio.";
	static final String DEMASIADOS_EJERCICIOS = "Una rutina puede tener como máximo " + ReglasRutina.EJERCICIOS_MAXIMOS
			+ " ejercicios.";
	static final String EJERCICIO_VACIO = "Hay un ejercicio vacío.";
	static final String NOMBRES_REPETIDOS = "La rutina tiene ejercicios con el mismo nombre.";
	static final String NOMBRE_EJERCICIO_VACIO = "Escribe el nombre del ejercicio.";
	static final String NOMBRE_EJERCICIO_LARGO = "El nombre del ejercicio puede tener como máximo "
			+ ReglasRutina.LONGITUD_MAXIMA_NOMBRE + " caracteres.";
	static final String FALTAN_SERIES = "Faltan las series.";
	static final String SERIES_FUERA_DE_RANGO = "Las series deben estar entre 1 y " + ReglasRutina.SERIES_MAXIMAS + ".";
	static final String FALTAN_REPETICIONES = "Faltan las repeticiones.";
	static final String REPETICIONES_FUERA_DE_RANGO = "Las repeticiones deben estar entre 1 y "
			+ ReglasRutina.REPETICIONES_MAXIMAS + ".";
	static final String FALTAN_KILOS = "Faltan los kilos.";
	static final String KILOS_FUERA_DE_RANGO = "Los kilos deben estar entre 0 y " + ReglasRutina.KILOS_MAXIMOS + ".";
	static final String SERIE_EN_EL_FUTURO = "La serie no puede estar en el futuro.";

	private RutinasDtos() {
	}

	record NuevaRutina(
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

	record NuevoEjercicio(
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
			Integer repeticiones) {
	}

	/** Datos para anotar una serie. Si no viene {@code realizadaEn}, se usa la hora actual. */
	record NuevaSerie(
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

	record RutinaRespuesta(Long id, String nombre, List<EjercicioRespuesta> ejercicios) {

		static RutinaRespuesta desde(Rutina rutina) {
			return new RutinaRespuesta(rutina.getId(), rutina.getNombre(),
					rutina.getEjercicios().stream().map(EjercicioRespuesta::desde).toList());
		}
	}

	record EjercicioRespuesta(Long id, String nombre, int series, int repeticiones) {

		static EjercicioRespuesta desde(Ejercicio ejercicio) {
			return new EjercicioRespuesta(ejercicio.getId(), ejercicio.getNombre(), ejercicio.getSeries(),
					ejercicio.getRepeticiones());
		}
	}

	record SerieRespuesta(Long id, double kilos, int repeticiones, LocalDateTime realizadaEn) {

		static SerieRespuesta desde(SerieRealizada serie) {
			return new SerieRespuesta(serie.getId(), serie.getKilos(), serie.getRepeticiones(), serie.getRealizadaEn());
		}
	}

	record ProgresoRespuesta(String ejercicio, Sugerencia sugerencia, List<DiaRespuesta> historial) {
	}

	/** {@code kilos} es {@code null} si todavía no hay historial. */
	record Sugerencia(Double kilos, String mensaje) {
	}

	record DiaRespuesta(LocalDate fecha, double mejorKilos, List<SerieRespuesta> series) {

		static DiaRespuesta desde(LocalDate fecha, List<SerieRealizada> series) {
			return new DiaRespuesta(fecha, ReglasSugerencia.mejorKilos(series),
					series.stream().map(SerieRespuesta::desde).toList());
		}
	}
}
