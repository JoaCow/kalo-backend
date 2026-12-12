package ec.kalo.peso;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.Sincronizable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SincronizacionPesos implements Sincronizable<PesoSincronizado> {

	private final RegistroPesoRepository repositorio;

	SincronizacionPesos(RegistroPesoRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional
	public void aplicar(List<PesoSincronizado> pesos) {
		for (PesoSincronizado llegado : pesos) {
			repositorio.findByUuid(llegado.id()).ifPresentOrElse(guardado -> {
				if (llegado.modificadoEn().isAfter(guardado.getModificadoEn())) {
					guardado.actualizarDesde(llegado);
				}
				else {
					repositorio.reenviar(guardado.getId());
				}
			}, () -> repositorio.save(new RegistroPeso(llegado)));
		}
	}

	@Override
	@Transactional
	public CambiosDesde<PesoSincronizado> cambiosDesde(long version) {
		List<RegistroPeso> cambiados = repositorio.findByVersionGreaterThanOrderByVersion(version);
		return new CambiosDesde<>(cambiados.stream().map(RegistroPeso::aSincronizado).toList(),
				cambiados.stream().mapToLong(RegistroPeso::getVersion).max().orElse(version));
	}
}
