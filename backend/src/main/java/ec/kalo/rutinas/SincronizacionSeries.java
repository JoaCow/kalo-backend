package ec.kalo.rutinas;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.Sincronizable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SincronizacionSeries implements Sincronizable<SerieSincronizada> {

	private final SerieRealizadaRepository repositorio;

	SincronizacionSeries(SerieRealizadaRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional
	public void aplicar(List<SerieSincronizada> series) {
		for (SerieSincronizada llegada : series) {
			repositorio.findByUuid(llegada.id()).ifPresentOrElse(guardada -> {
				if (llegada.modificadoEn().isAfter(guardada.getModificadoEn())) {
					guardada.actualizarDesde(llegada);
				}
				else {
					repositorio.reenviar(guardada.getId());
				}
			}, () -> repositorio.save(new SerieRealizada(llegada)));
		}
	}

	@Override
	@Transactional
	public CambiosDesde<SerieSincronizada> cambiosDesde(long version) {
		List<SerieRealizada> cambiadas = repositorio.findByVersionGreaterThanOrderByVersion(version);
		return new CambiosDesde<>(cambiadas.stream().map(SerieRealizada::aSincronizada).toList(),
				cambiadas.stream().mapToLong(SerieRealizada::getVersion).max().orElse(version));
	}
}
