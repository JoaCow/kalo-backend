package ec.kalo.rutinas.internal.service;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.ReglasDeSincronizacion;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.rutinas.SerieSincronizada;
import ec.kalo.rutinas.internal.entity.SerieRealizada;
import ec.kalo.rutinas.internal.mapper.RutinaMapper;
import ec.kalo.rutinas.internal.repository.SerieRealizadaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** La sincronización de series, con las {@link ReglasDeSincronizacion}. Se usa a través de {@code RutinasApi}. */
@Component
class SincronizacionSeries {

	private final SerieRealizadaRepository repositorio;
	private final CatalogoDeEjercicios catalogo;

	SincronizacionSeries(SerieRealizadaRepository repositorio, CatalogoDeEjercicios catalogo) {
		this.repositorio = repositorio;
		this.catalogo = catalogo;
	}

	@Transactional
	void aplicar(List<SerieSincronizada> series) {
		for (SerieSincronizada llegada : series) {
			repositorio.findByUuidAndUsuarioId(llegada.id(), UsuarioActual.id()).ifPresentOrElse(guardada -> {
				if (llegada.modificadoEn().isAfter(guardada.getModificadoEn())) {
					RutinaMapper.actualizar(guardada, llegada, catalogo.buscarOCrear(llegada.ejercicio()));
				}
				else {
					repositorio.reenviar(guardada.getId());
				}
			}, () -> repositorio.save(RutinaMapper.nueva(llegada, catalogo.buscarOCrear(llegada.ejercicio()))));
		}
	}

	@Transactional
	CambiosDesde<SerieSincronizada> cambiosDesde(long version) {
		List<SerieRealizada> cambiadas = repositorio.findByUsuarioIdAndVersionGreaterThanOrderByVersion(UsuarioActual.id(), version);
		return new CambiosDesde<>(cambiadas.stream().map(RutinaMapper::aSincronizada).toList(),
				cambiadas.stream().mapToLong(SerieRealizada::getVersion).max().orElse(version));
	}
}
