package ec.kalo.rutinas;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.Sincronizable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SincronizacionRutinas implements Sincronizable<RutinaSincronizada> {

	private final RutinaRepository repositorio;

	SincronizacionRutinas(RutinaRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional
	public void aplicar(List<RutinaSincronizada> rutinas) {
		for (RutinaSincronizada llegada : rutinas) {
			repositorio.findByUuid(llegada.id()).ifPresentOrElse(guardada -> {
				if (llegada.modificadoEn().isAfter(guardada.getModificadoEn())) {
					guardada.actualizarDesde(llegada);
				}
				else {
					repositorio.reenviar(guardada.getId());
				}
			}, () -> repositorio.save(new Rutina(llegada)));
		}
	}

	@Override
	@Transactional
	public CambiosDesde<RutinaSincronizada> cambiosDesde(long version) {
		List<Rutina> cambiadas = repositorio.findByVersionGreaterThanOrderByVersion(version);
		return new CambiosDesde<>(cambiadas.stream().map(Rutina::aSincronizada).toList(),
				cambiadas.stream().mapToLong(Rutina::getVersion).max().orElse(version));
	}
}
