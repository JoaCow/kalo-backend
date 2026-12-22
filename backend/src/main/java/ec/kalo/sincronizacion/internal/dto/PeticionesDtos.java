package ec.kalo.sincronizacion.internal.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import ec.kalo.sincronizacion.SincronizacionDtos.Cambios;

/** Lo que entra por HTTP en la sincronización con el iPhone. */
public final class PeticionesDtos {

	private PeticionesDtos() {
	}

	/** Cada elemento se valida aparte en el servicio, para decir cuál falló. */
	public record PeticionSincronizacion(
			@NotNull(message = "Falta «desde».")
			@PositiveOrZero(message = "«desde» no puede ser negativo.")
			Long desde,

			@NotNull(message = "Faltan los cambios.")
			Cambios cambios) {
	}
}
