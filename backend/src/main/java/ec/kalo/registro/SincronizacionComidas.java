package ec.kalo.registro;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.Sincronizable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SincronizacionComidas implements Sincronizable<ComidaSincronizada> {

	private final ComidaRepository repositorio;

	SincronizacionComidas(ComidaRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional
	public void aplicar(List<ComidaSincronizada> comidas) {
		for (ComidaSincronizada llegada : comidas) {
			repositorio.findByUuid(llegada.id()).ifPresentOrElse(guardada -> {
				if (llegada.modificadoEn().isAfter(guardada.getModificadoEn())) {
					guardada.actualizarDesde(llegada);
				}
				else {
					repositorio.reenviar(guardada.getId());
				}
			}, () -> repositorio.save(new Comida(llegada)));
		}
	}

	@Override
	@Transactional
	public CambiosDesde<ComidaSincronizada> cambiosDesde(long version) {
		List<Comida> cambiadas = repositorio.findByVersionGreaterThanOrderByVersion(version);
		return new CambiosDesde<>(cambiadas.stream().map(Comida::aSincronizada).toList(),
				cambiadas.stream().mapToLong(Comida::getVersion).max().orElse(version));
	}
}
