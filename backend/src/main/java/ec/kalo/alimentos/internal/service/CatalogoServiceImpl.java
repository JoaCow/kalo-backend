package ec.kalo.alimentos.internal.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import ec.kalo.alimentos.AlimentosApi;
import ec.kalo.alimentos.ProductoSincronizado;
import ec.kalo.alimentos.internal.dto.AlimentosDtos.DatosProducto;
import ec.kalo.alimentos.internal.dto.Producto;
import ec.kalo.alimentos.internal.entity.ProductoPropio;
import ec.kalo.alimentos.internal.mapper.ProductoMapper;
import ec.kalo.alimentos.internal.repository.ProductoPropioRepository;
import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.UsuarioActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * El servicio del módulo: atiende al controlador y es también la puerta {@link AlimentosApi}. Busca primero en el
 * catálogo propio y después en internet, a través de {@link BuscadorDeProductos} (hoy, Open Food Facts).
 */
@Service
class CatalogoServiceImpl implements CatalogoService, AlimentosApi {

	private final ProductoPropioRepository propios;
	private final BuscadorDeProductos internet;

	CatalogoServiceImpl(ProductoPropioRepository propios, BuscadorDeProductos internet) {
		this.propios = propios;
		this.internet = internet;
	}

	/** Sin {@code @Transactional}, para no retener una conexión a la base mientras responde internet. */
	@Override
	public Optional<Producto> buscarPorCodigoBarras(String codigoBarras) {
		return propios.findByUsuarioIdAndCodigoBarras(UsuarioActual.id(), codigoBarras)
			.map(ProductoMapper::aProducto)
			.or(() -> internet.buscarPorCodigoBarras(codigoBarras));
	}

	/** Si el usuario ya tenía ese código, lo reemplaza entero: esta ruta no trae macros ni porción, quedan sin dato. */
	@Override
	@Transactional
	public Producto guardar(String codigoBarras, DatosProducto datos) {
		ProductoPropio producto = propios.findByUsuarioIdAndCodigoBarras(UsuarioActual.id(), codigoBarras)
			.map(guardado -> {
				guardado.reemplazar(datos.nombre(), datos.kcalPor100Gramos(), datos.cantidadEnvase(),
						LocalDateTime.now());
				guardado.ponerMacrosYPorcion(null, null, null, null);
				return guardado;
			})
			.orElseGet(() -> propios.save(new ProductoPropio(codigoBarras, datos.nombre(), datos.kcalPor100Gramos(),
					datos.cantidadEnvase())));
		return ProductoMapper.aProducto(producto);
	}

	@Override
	public boolean existeProductoPropio(String codigoBarras) {
		return propios.existsByUsuarioIdAndCodigoBarras(UsuarioActual.id(), codigoBarras);
	}

	@Override
	@Transactional
	public void aplicarProductos(List<ProductoSincronizado> productos) {
		for (ProductoSincronizado llegado : productos) {
			propios.findByUsuarioIdAndCodigoBarras(UsuarioActual.id(), llegado.codigoBarras()).ifPresentOrElse(guardado -> {
				if (llegado.modificadoEn().isAfter(guardado.getModificadoEn())) {
					ProductoMapper.actualizar(guardado, llegado);
				}
				else {
					propios.reenviar(guardado.getId());
				}
			}, () -> propios.save(ProductoMapper.nuevo(llegado)));
		}
	}

	@Override
	@Transactional
	public CambiosDesde<ProductoSincronizado> productosDesde(long version) {
		List<ProductoPropio> cambiados = propios.findByUsuarioIdAndVersionGreaterThanOrderByVersion(UsuarioActual.id(), version);
		return new CambiosDesde<>(cambiados.stream().map(ProductoMapper::aSincronizado).toList(),
				cambiados.stream().mapToLong(ProductoPropio::getVersion).max().orElse(version));
	}
}
