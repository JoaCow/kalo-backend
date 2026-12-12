package ec.kalo.alimentos;

import java.util.Optional;

import ec.kalo.alimentos.AlimentosDtos.DatosProducto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Busca primero en el catálogo propio y después en internet. {@code @Primary} hace que Spring entregue esta
 * clase a quien pida un {@link BuscadorDeProductos}, porque hay dos implementaciones.
 */
@Service
@Primary
class CatalogoService implements BuscadorDeProductos {

	private final ProductoPropioRepository propios;
	private final BuscadorDeProductos internet;

	CatalogoService(ProductoPropioRepository propios,
			@Qualifier("openFoodFactsBuscador") BuscadorDeProductos internet) {
		this.propios = propios;
		this.internet = internet;
	}

	/** Sin {@code @Transactional}, para no retener una conexión a la base mientras responde internet. */
	@Override
	public Optional<Producto> buscarPorCodigoBarras(String codigoBarras) {
		return propios.findById(codigoBarras)
			.map(ProductoPropio::aProducto)
			.or(() -> internet.buscarPorCodigoBarras(codigoBarras));
	}

	/** Guarda el producto en el catálogo propio, o lo reemplaza si el código ya estaba. */
	Producto guardar(String codigoBarras, DatosProducto datos) {
		return propios.save(new ProductoPropio(codigoBarras, datos.nombre(), datos.kcalPor100Gramos(),
				datos.cantidadEnvase())).aProducto();
	}
}
