package ec.kalo.sincronizacion;

import java.util.List;
import java.util.Objects;

import ec.kalo.ajustes.AjustesSincronizados;
import ec.kalo.alimentos.ProductoSincronizado;
import ec.kalo.peso.PesoSincronizado;
import ec.kalo.registro.ComidaSincronizada;
import ec.kalo.rutinas.RutinaSincronizada;
import ec.kalo.rutinas.SerieSincronizada;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** Lo que entra y sale por HTTP en la sincronización con el iPhone. */
final class SincronizacionDtos {

	private SincronizacionDtos() {
	}

	/** Cada elemento se valida aparte en {@link SincronizacionService}, para decir cuál falló. */
	record PeticionSincronizacion(
			@NotNull(message = "Falta «desde».")
			@PositiveOrZero(message = "«desde» no puede ser negativo.")
			Long desde,

			@NotNull(message = "Faltan los cambios.")
			Cambios cambios) {
	}

	/** Una lista que no viene se toma como vacía. */
	record Cambios(List<ComidaSincronizada> comidas, List<PesoSincronizado> pesos, List<RutinaSincronizada> rutinas,
			List<SerieSincronizada> series, List<ProductoSincronizado> productos, List<AjustesSincronizados> ajustes) {

		Cambios {
			comidas = Objects.requireNonNullElse(comidas, List.of());
			pesos = Objects.requireNonNullElse(pesos, List.of());
			rutinas = Objects.requireNonNullElse(rutinas, List.of());
			series = Objects.requireNonNullElse(series, List.of());
			productos = Objects.requireNonNullElse(productos, List.of());
			ajustes = Objects.requireNonNullElse(ajustes, List.of());
		}
	}

	record RespuestaSincronizacion(long cursor, Cambios cambios) {
	}
}
