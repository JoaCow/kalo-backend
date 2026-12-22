package ec.kalo.peso.internal.service;

import java.time.LocalDate;
import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.peso.PesoApi;
import ec.kalo.peso.PesoSincronizado;
import ec.kalo.peso.internal.dto.PesoDtos.NuevoPeso;
import ec.kalo.peso.internal.dto.PesoDtos.PesoRespuesta;
import ec.kalo.peso.internal.entity.RegistroPeso;
import ec.kalo.peso.internal.mapper.PesoMapper;
import ec.kalo.peso.internal.repository.RegistroPesoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** El servicio del módulo: atiende al controlador y es también la puerta {@link PesoApi}. */
@Service
class PesoServiceImpl implements PesoService, PesoApi {

	private final RegistroPesoRepository repositorio;

	PesoServiceImpl(RegistroPesoRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional
	public PesoRespuesta registrar(NuevoPeso datos) {
		LocalDate fecha = datos.fecha() != null ? datos.fecha() : LocalDate.now();
		return PesoMapper.aRespuesta(repositorio.save(new RegistroPeso(datos.kilos(), fecha)));
	}

	@Override
	@Transactional(readOnly = true)
	public List<PesoRespuesta> historial() {
		return repositorio.findByUsuarioIdAndBorradoFalseOrderByFechaDescIdDesc(UsuarioActual.id()).stream().map(PesoMapper::aRespuesta).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Page<PesoRespuesta> pagina(Pageable pagina) {
		return repositorio.findByUsuarioIdAndBorradoFalse(UsuarioActual.id(), pagina).map(PesoMapper::aRespuesta);
	}

	/** Si no viene {@code fecha}, se conserva la que tenía. */
	@Override
	@Transactional
	public PesoRespuesta editar(long id, NuevoPeso datos) {
		RegistroPeso registro = buscar(id);
		registro.editar(datos.kilos(), datos.fecha() != null ? datos.fecha() : registro.getFecha());
		return PesoMapper.aRespuesta(registro);
	}

	@Override
	@Transactional
	public void borrar(long id) {
		buscar(id).borrar();
	}

	private RegistroPeso buscar(long id) {
		return repositorio.findByIdAndUsuarioIdAndBorradoFalse(id, UsuarioActual.id())
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe un registro de peso con id " + id + "."));
	}

	@Override
	@Transactional
	public void aplicarPesos(List<PesoSincronizado> pesos) {
		for (PesoSincronizado llegado : pesos) {
			repositorio.findByUuidAndUsuarioId(llegado.id(), UsuarioActual.id()).ifPresentOrElse(guardado -> {
				if (llegado.modificadoEn().isAfter(guardado.getModificadoEn())) {
					PesoMapper.actualizar(guardado, llegado);
				}
				else {
					repositorio.reenviar(guardado.getId());
				}
			}, () -> repositorio.save(PesoMapper.nuevo(llegado)));
		}
	}

	@Override
	@Transactional
	public CambiosDesde<PesoSincronizado> pesosDesde(long version) {
		List<RegistroPeso> cambiados = repositorio.findByUsuarioIdAndVersionGreaterThanOrderByVersion(UsuarioActual.id(), version);
		return new CambiosDesde<>(cambiados.stream().map(PesoMapper::aSincronizado).toList(),
				cambiados.stream().mapToLong(RegistroPeso::getVersion).max().orElse(version));
	}
}
