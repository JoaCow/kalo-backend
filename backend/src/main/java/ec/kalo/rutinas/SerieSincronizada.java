package ec.kalo.rutinas;

import java.time.LocalDateTime;
import java.util.UUID;

import ec.kalo.rutinas.internal.dto.RutinasDtos;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import ec.kalo.compartido.ReglasDeSincronizacion;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Una serie hecha, tal como viaja en la sincronización. Va por nombre de ejercicio y no por id, así el progreso
 * sobrevive aunque se borre la rutina. Es parte de la API del módulo.
 */
public record SerieSincronizada(
		@NotNull(message = ReglasDeSincronizacion.FALTA_ID)
		UUID id,

		@NotBlank(message = RutinasDtos.NOMBRE_EJERCICIO_VACIO)
		@Size(max = ReglasRutina.LONGITUD_MAXIMA_NOMBRE, message = RutinasDtos.NOMBRE_EJERCICIO_LARGO)
		String ejercicio,

		@NotNull(message = RutinasDtos.FALTAN_KILOS)
		@DecimalMin(value = "0", message = RutinasDtos.KILOS_FUERA_DE_RANGO)
		@DecimalMax(value = ReglasRutina.KILOS_MAXIMOS, message = RutinasDtos.KILOS_FUERA_DE_RANGO)
		Double kilos,

		@NotNull(message = RutinasDtos.FALTAN_REPETICIONES)
		@Min(value = 1, message = RutinasDtos.REPETICIONES_FUERA_DE_RANGO)
		@Max(value = ReglasRutina.REPETICIONES_MAXIMAS, message = RutinasDtos.REPETICIONES_FUERA_DE_RANGO)
		Integer repeticiones,

		@NotNull(message = "Falta la hora de la serie.")
		@PastOrPresent(message = RutinasDtos.SERIE_EN_EL_FUTURO)
		LocalDateTime realizadaEn,

		@NotNull(message = ReglasDeSincronizacion.FALTA_MODIFICADO_EN)
		LocalDateTime modificadoEn,

		boolean borrado) {
}
