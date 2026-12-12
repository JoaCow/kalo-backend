package ec.kalo.ajustes;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.Sincronizable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Como hay un solo registro de ajustes, todo lo que llega se compara con esa fila. */
@Service
class SincronizacionAjustes implements Sincronizable<AjustesSincronizados> {

	private final AjustesRepository repositorio;

	SincronizacionAjustes(AjustesRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional
	public void aplicar(List<AjustesSincronizados> ajustes) {
		for (AjustesSincronizados llegados : ajustes) {
			repositorio.findById(Ajustes.ID_UNICO).ifPresentOrElse(guardados -> {
				if (llegados.modificadoEn().isAfter(guardados.getModificadoEn())) {
					guardados.actualizarDesde(llegados);
				}
				else {
					repositorio.reenviar();
				}
			}, () -> repositorio.save(new Ajustes(llegados)));
		}
	}

	/** Trae 0 o 1 registro: si nunca se guardaron ajustes, no inventa unos por defecto. */
	@Override
	@Transactional
	public CambiosDesde<AjustesSincronizados> cambiosDesde(long version) {
		List<Ajustes> cambiados = repositorio.findByVersionGreaterThan(version);
		return new CambiosDesde<>(cambiados.stream().map(Ajustes::aSincronizados).toList(),
				cambiados.stream().mapToLong(Ajustes::getVersion).max().orElse(version));
	}
}
