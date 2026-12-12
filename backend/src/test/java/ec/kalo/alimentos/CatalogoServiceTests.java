package ec.kalo.alimentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import ec.kalo.alimentos.AlimentosDtos.DatosProducto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** El repositorio es un doble que guarda en un mapa, e internet es otro doble. */
class CatalogoServiceTests {

	private static final String CODIGO = "7862127130502";

	private final Map<String, ProductoPropio> guardados = new HashMap<>();
	private final ProductoPropioRepository propios = mock();
	private final BuscadorDeProductos internet = mock();
	private final CatalogoService catalogo = new CatalogoService(propios, internet);

	@BeforeEach
	void prepararElRepositorio() {
		when(propios.findById(any())).thenAnswer(llamada -> Optional.ofNullable(guardados.get(llamada.getArgument(0))));
		when(propios.save(any())).thenAnswer(llamada -> {
			ProductoPropio producto = llamada.getArgument(0);
			guardados.put(producto.aProducto().codigoBarras(), producto);
			return producto;
		});
	}

	@Test
	void siEstaEnElCatalogoPropioNoConsultaInternet() {
		catalogo.guardar(CODIGO, new DatosProducto(" Agua mineral ", 0.0, 500.0));

		assertThat(catalogo.buscarPorCodigoBarras(CODIGO)).contains(new Producto(CODIGO, "Agua mineral", 0.0, null, null, null, 500.0));
		verify(internet, never()).buscarPorCodigoBarras(any());
	}

	@Test
	void guardarOtraVezReemplazaElProducto() {
		catalogo.guardar(CODIGO, new DatosProducto("Jugo", 45.0, 1000.0));
		catalogo.guardar(CODIGO, new DatosProducto("Jugo de mora", 48.5, null));

		assertThat(catalogo.buscarPorCodigoBarras(CODIGO)).contains(new Producto(CODIGO, "Jugo de mora", 48.5, null, null, null, null));
		assertThat(guardados).hasSize(1);
	}

	@Test
	void siNoEstaLoBuscaEnInternetYNoGuardaUnaCopia() {
		var galletas = new Producto(CODIGO, "Galletas", 450.0, null, null, null, 300.0);
		when(internet.buscarPorCodigoBarras(CODIGO)).thenReturn(Optional.of(galletas));

		assertThat(catalogo.buscarPorCodigoBarras(CODIGO)).contains(galletas);
		verify(propios, never()).save(any());
	}
}
