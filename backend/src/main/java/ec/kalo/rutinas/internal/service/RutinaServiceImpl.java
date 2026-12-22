package ec.kalo.rutinas.internal.service;

import java.text.Collator;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.rutinas.RutinaSincronizada;
import ec.kalo.rutinas.RutinasApi;
import ec.kalo.rutinas.SerieSincronizada;
import ec.kalo.rutinas.internal.dto.RutinasDtos.NuevaRutina;
import ec.kalo.rutinas.internal.dto.RutinasDtos.RutinaRespuesta;
import ec.kalo.rutinas.internal.entity.Ejercicio;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import ec.kalo.rutinas.internal.entity.Rutina;
import ec.kalo.rutinas.internal.entity.Rutina.DatosEjercicio;
import ec.kalo.rutinas.internal.mapper.RutinaMapper;
import ec.kalo.rutinas.internal.repository.RutinaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * El servicio principal del módulo: atiende al controlador de rutinas y es también la puerta {@link RutinasApi}.
 * La sincronización de rutinas y de series la delega en sus clases, y los músculos en {@link MusculoService}.
 */
@Service
class RutinaServiceImpl implements RutinaService, RutinasApi {

	private final RutinaRepository repositorio;
	private final CatalogoDeEjercicios catalogo;
	private final SincronizacionRutinas sincronizacionRutinas;
	private final SincronizacionSeries sincronizacionSeries;
	private final MusculoService musculos;

	RutinaServiceImpl(RutinaRepository repositorio, CatalogoDeEjercicios catalogo,
			SincronizacionRutinas sincronizacionRutinas, SincronizacionSeries sincronizacionSeries,
			MusculoService musculos) {
		this.repositorio = repositorio;
		this.catalogo = catalogo;
		this.sincronizacionRutinas = sincronizacionRutinas;
		this.sincronizacionSeries = sincronizacionSeries;
		this.musculos = musculos;
	}

	/** Ordena en Java: en esta Mac, PostgreSQL pone las minúsculas y las tildes al final. */
	@Override
	@Transactional(readOnly = true)
	public List<RutinaRespuesta> listar() {
		Collator alfabeto = Collator.getInstance(Locale.of("es"));
		return repositorio.findByUsuarioIdAndBorradoFalse(UsuarioActual.id())
			.stream()
			.sorted(Comparator.comparing(Rutina::getNombre, alfabeto).thenComparing(Rutina::getId))
			.map(RutinaMapper::aRespuesta)
			.toList();
	}

	@Override
	@Transactional
	public RutinaRespuesta crear(NuevaRutina datos) {
		Rutina rutina = new Rutina(datos.nombre());
		datos.ejercicios().forEach(e -> rutina.agregarEjercicio(catalogo.conMusculos(e.nombre(), e.musculos()),
				e.series(), e.repeticiones()));
		return RutinaMapper.aRespuesta(repositorio.save(rutina));
	}

	@Override
	@Transactional
	public RutinaRespuesta editar(long id, NuevaRutina datos) {
		Rutina rutina = buscar(id);
		Map<String, UUID> actuales = rutina.getEjercicios().stream()
			.collect(Collectors.toMap(e -> ReglasRutina.normalizar(e.getNombre()), Ejercicio::getUuid));
		List<DatosEjercicio> ejercicios = datos.ejercicios().stream()
			.map(e -> new DatosEjercicio(
					actuales.getOrDefault(ReglasRutina.normalizar(e.nombre()), UUID.randomUUID()),
					catalogo.conMusculos(e.nombre(), e.musculos()), e.series(), e.repeticiones()))
			.toList();
		rutina.actualizar(datos.nombre(), LocalDateTime.now(), false, ejercicios);
		repositorio.flush();
		return RutinaMapper.aRespuesta(rutina);
	}

	@Override
	@Transactional
	public void borrar(long id) {
		buscar(id).borrar();
	}

	private Rutina buscar(long id) {
		return repositorio.findByIdAndUsuarioIdAndBorradoFalse(id, UsuarioActual.id())
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe una rutina con id " + id + "."));
	}

	@Override
	public void aplicarRutinas(List<RutinaSincronizada> rutinas) {
		sincronizacionRutinas.aplicar(rutinas);
	}

	@Override
	public CambiosDesde<RutinaSincronizada> rutinasDesde(long version) {
		return sincronizacionRutinas.cambiosDesde(version);
	}

	@Override
	public void aplicarSeries(List<SerieSincronizada> series) {
		sincronizacionSeries.aplicar(series);
	}

	@Override
	public CambiosDesde<SerieSincronizada> seriesDesde(long version) {
		return sincronizacionSeries.cambiosDesde(version);
	}

	@Override
	public Set<String> codigosDeMusculos() {
		return musculos.codigos();
	}
}
