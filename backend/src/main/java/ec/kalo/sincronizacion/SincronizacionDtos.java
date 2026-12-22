package ec.kalo.sincronizacion;

import java.util.List;
import java.util.Objects;

import ec.kalo.ajustes.AjustesSincronizados;
import ec.kalo.alimentos.ProductoSincronizado;
import ec.kalo.peso.PesoSincronizado;
import ec.kalo.registro.ComidaSincronizada;
import ec.kalo.rutinas.RutinaSincronizada;
import ec.kalo.rutinas.SerieSincronizada;

/** Los cambios que entran y salen en la sincronización con el iPhone. Es parte de la API del módulo. */
public final class SincronizacionDtos {

	private SincronizacionDtos() {
	}

	/** Una lista que no viene se toma como vacía. */
	public record Cambios(List<ComidaSincronizada> comidas, List<PesoSincronizado> pesos, List<RutinaSincronizada> rutinas,
			List<SerieSincronizada> series, List<ProductoSincronizado> productos, List<AjustesSincronizados> ajustes) {

		public Cambios {
			comidas = Objects.requireNonNullElse(comidas, List.of());
			pesos = Objects.requireNonNullElse(pesos, List.of());
			rutinas = Objects.requireNonNullElse(rutinas, List.of());
			series = Objects.requireNonNullElse(series, List.of());
			productos = Objects.requireNonNullElse(productos, List.of());
			ajustes = Objects.requireNonNullElse(ajustes, List.of());
		}
	}

	public record RespuestaSincronizacion(long cursor, Cambios cambios) {
	}
}
