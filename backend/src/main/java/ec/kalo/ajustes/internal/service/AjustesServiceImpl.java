package ec.kalo.ajustes.internal.service;

import java.util.List;

import ec.kalo.ajustes.AjustesApi;
import ec.kalo.ajustes.AjustesSincronizados;
import ec.kalo.ajustes.internal.entity.Ajustes;
import ec.kalo.ajustes.internal.mapper.AjustesMapper;
import ec.kalo.ajustes.internal.repository.AjustesRepository;
import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.compartido.UsuarioActual;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * El servicio del módulo: atiende al controlador y es también la puerta {@link AjustesApi}. Cada usuario tiene un
 * solo registro de ajustes: todo lo que llega se compara con esa fila.
 */
@Service
class AjustesServiceImpl implements AjustesService, AjustesApi {

	static final String SIN_AJUSTES = "Todavía no hay ajustes guardados.";

	private final AjustesRepository repositorio;

	AjustesServiceImpl(AjustesRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional(readOnly = true)
	public AjustesSincronizados obtener() {
		return repositorio.findByUsuarioId(UsuarioActual.id())
			.map(AjustesMapper::aSincronizados)
			.orElseThrow(() -> new RecursoNoEncontradoException(SIN_AJUSTES));
	}

	@Override
	@Transactional
	public AjustesSincronizados guardar(AjustesSincronizados ajustes) {
		aplicar(ajustes);
		return obtener();
	}

	@Override
	@Transactional
	public void aplicarAjustes(List<AjustesSincronizados> ajustes) {
		ajustes.forEach(this::aplicar);
	}

	@Override
	@Transactional
	public CambiosDesde<AjustesSincronizados> ajustesDesde(long version) {
		List<Ajustes> cambiados = repositorio.findByUsuarioIdAndVersionGreaterThan(UsuarioActual.id(), version);
		return new CambiosDesde<>(cambiados.stream().map(AjustesMapper::aSincronizados).toList(),
				cambiados.stream().mapToLong(Ajustes::getVersion).max().orElse(version));
	}

	/** Gana el {@code modificadoEn} más reciente; si gana el guardado, se reenvía para que baje al iPhone. */
	private void aplicar(AjustesSincronizados llegados) {
		repositorio.findByUsuarioId(UsuarioActual.id()).ifPresentOrElse(guardados -> {
			if (llegados.modificadoEn().isAfter(guardados.getModificadoEn())) {
				AjustesMapper.actualizar(guardados, llegados);
			}
			else {
				repositorio.reenviar(UsuarioActual.id());
			}
		}, () -> repositorio.save(AjustesMapper.nuevos(llegados)));
	}
}
