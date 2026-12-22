package ec.kalo.rutinas.internal.service;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.ReglasDeSincronizacion;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.rutinas.RutinaSincronizada;
import ec.kalo.rutinas.internal.entity.Rutina;
import ec.kalo.rutinas.internal.mapper.RutinaMapper;
import ec.kalo.rutinas.internal.repository.RutinaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** La sincronización de rutinas, con las {@link ReglasDeSincronizacion}. Se usa a través de {@code RutinasApi}. */
@Component
class SincronizacionRutinas {

	private final RutinaRepository repositorio;
	private final CatalogoDeEjercicios catalogo;

	SincronizacionRutinas(RutinaRepository repositorio, CatalogoDeEjercicios catalogo) {
		this.repositorio = repositorio;
		this.catalogo = catalogo;
	}

	@Transactional
	void aplicar(List<RutinaSincronizada> rutinas) {
		for (RutinaSincronizada llegada : rutinas) {
			repositorio.findByUuidAndUsuarioId(llegada.id(), UsuarioActual.id()).ifPresentOrElse(guardada -> {
				if (llegada.modificadoEn().isAfter(guardada.getModificadoEn())) {
					RutinaMapper.actualizar(guardada, llegada, catalogo::paraEjercicio);
				}
				else {
					repositorio.reenviar(guardada.getId());
				}
			}, () -> repositorio.save(RutinaMapper.nueva(llegada, catalogo::paraEjercicio)));
		}
	}

	@Transactional
	CambiosDesde<RutinaSincronizada> cambiosDesde(long version) {
		List<Rutina> cambiadas = repositorio.findByUsuarioIdAndVersionGreaterThanOrderByVersion(UsuarioActual.id(), version);
		return new CambiosDesde<>(cambiadas.stream().map(RutinaMapper::aSincronizada).toList(),
				cambiadas.stream().mapToLong(Rutina::getVersion).max().orElse(version));
	}
}
