package ec.kalo.rutinas;

import java.util.UUID;

import ec.kalo.compartido.Sincronizable;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Un ejercicio dentro de una {@link RutinaSincronizada}. Es parte de la API pública del módulo. */
public record EjercicioSincronizado(
		@NotNull(message = Sincronizable.FALTA_ID)
		UUID id,

		@NotBlank(message = RutinasDtos.NOMBRE_EJERCICIO_VACIO)
		@Size(max = ReglasRutina.LONGITUD_MAXIMA_NOMBRE, message = RutinasDtos.NOMBRE_EJERCICIO_LARGO)
		String nombre,

		@NotNull(message = RutinasDtos.FALTAN_SERIES)
		@Min(value = 1, message = RutinasDtos.SERIES_FUERA_DE_RANGO)
		@Max(value = ReglasRutina.SERIES_MAXIMAS, message = RutinasDtos.SERIES_FUERA_DE_RANGO)
		Integer series,

		@NotNull(message = RutinasDtos.FALTAN_REPETICIONES)
		@Min(value = 1, message = RutinasDtos.REPETICIONES_FUERA_DE_RANGO)
		@Max(value = ReglasRutina.REPETICIONES_MAXIMAS, message = RutinasDtos.REPETICIONES_FUERA_DE_RANGO)
		Integer repeticiones) {
}
