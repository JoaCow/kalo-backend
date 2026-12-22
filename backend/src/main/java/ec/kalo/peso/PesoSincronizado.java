package ec.kalo.peso;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import ec.kalo.compartido.ReglasDeSincronizacion;
import ec.kalo.peso.internal.dto.PesoDtos;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

/** Un registro de peso tal como viaja en la sincronización con el iPhone. Es parte de la API del módulo. */
public record PesoSincronizado(
		@NotNull(message = ReglasDeSincronizacion.FALTA_ID)
		UUID id,

		@NotNull(message = PesoDtos.FALTA_EL_PESO)
		@DecimalMin(value = PesoDtos.KILOS_MINIMOS, message = PesoDtos.FUERA_DE_RANGO)
		@DecimalMax(value = PesoDtos.KILOS_MAXIMOS, message = PesoDtos.FUERA_DE_RANGO)
		Double kilos,

		@NotNull(message = "Falta la fecha del peso.")
		@PastOrPresent(message = PesoDtos.EN_EL_FUTURO)
		LocalDate fecha,

		@NotNull(message = ReglasDeSincronizacion.FALTA_MODIFICADO_EN)
		LocalDateTime modificadoEn,

		boolean borrado) {
}
