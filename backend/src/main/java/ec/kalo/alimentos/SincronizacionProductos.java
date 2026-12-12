package ec.kalo.alimentos;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.Sincronizable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SincronizacionProductos implements Sincronizable<ProductoSincronizado> {

	private final ProductoPropioRepository repositorio;

	SincronizacionProductos(ProductoPropioRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional
	public void aplicar(List<ProductoSincronizado> productos) {
		for (ProductoSincronizado llegado : productos) {
			repositorio.findById(llegado.codigoBarras()).ifPresentOrElse(guardado -> {
				if (llegado.modificadoEn().isAfter(guardado.getModificadoEn())) {
					repositorio.save(new ProductoPropio(llegado));
				}
				else {
					repositorio.reenviar(guardado.getCodigoBarras());
				}
			}, () -> repositorio.save(new ProductoPropio(llegado)));
		}
	}

	@Override
	@Transactional
	public CambiosDesde<ProductoSincronizado> cambiosDesde(long version) {
		List<ProductoPropio> cambiados = repositorio.findByVersionGreaterThanOrderByVersion(version);
		return new CambiosDesde<>(cambiados.stream().map(ProductoPropio::aSincronizado).toList(),
				cambiados.stream().mapToLong(ProductoPropio::getVersion).max().orElse(version));
	}
}
