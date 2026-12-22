package ec.kalo.rutinas.internal.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.rutinas.internal.dto.RutinasDtos.NuevaSerie;
import ec.kalo.rutinas.internal.dto.RutinasDtos.ProgresoRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.SerieRespuesta;
import ec.kalo.rutinas.internal.entity.Ejercicio;
import ec.kalo.rutinas.internal.entity.SerieRealizada;
import ec.kalo.rutinas.internal.mapper.RutinaMapper;
import ec.kalo.rutinas.internal.repository.EjercicioRepository;
import ec.kalo.rutinas.internal.repository.SerieRealizadaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProgresoServiceImpl implements ProgresoService {

	private final EjercicioRepository ejercicios;
	private final SerieRealizadaRepository series;

	ProgresoServiceImpl(EjercicioRepository ejercicios, SerieRealizadaRepository series) {
		this.ejercicios = ejercicios;
		this.series = series;
	}

	@Override
	@Transactional
	public SerieRespuesta anotar(long idEjercicio, NuevaSerie datos) {
		LocalDateTime realizadaEn = datos.realizadaEn() != null ? datos.realizadaEn() : LocalDateTime.now();
		SerieRealizada serie = new SerieRealizada(buscarEjercicio(idEjercicio), datos.kilos(), datos.repeticiones(),
				realizadaEn);
		return RutinaMapper.aRespuesta(series.save(serie));
	}

	@Override
	@Transactional(readOnly = true)
	public ProgresoRespuesta progresoDe(long idEjercicio) {
		Ejercicio ejercicio = buscarEjercicio(idEjercicio);
		List<SerieRealizada> anotadas = series
			.findByCatalogoAndBorradoFalseOrderByRealizadaEnAscIdAsc(ejercicio.getCatalogo());
		// Un TreeMap al revés deja los días ordenados del más reciente al más antiguo.
		TreeMap<LocalDate, List<SerieRealizada>> porDia = anotadas.stream()
			.collect(Collectors.groupingBy(SerieRealizada::dia, () -> new TreeMap<>(Comparator.reverseOrder()),
					Collectors.toList()));
		List<SerieRealizada> ultimoDia = porDia.isEmpty() ? List.of() : porDia.firstEntry().getValue();
		return new ProgresoRespuesta(ejercicio.getNombre(), ReglasSugerencia.sugerir(ejercicio, ultimoDia),
				porDia.entrySet().stream()
					.map(dia -> RutinaMapper.aDia(dia.getKey(), ReglasSugerencia.mejorKilos(dia.getValue()), dia.getValue()))
					.toList());
	}

	@Override
	@Transactional
	public void borrarSerie(long id) {
		series.findByIdAndUsuarioIdAndBorradoFalse(id, UsuarioActual.id())
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe una serie con id " + id + "."))
			.borrar();
	}

	/** Los ejercicios de una rutina borrada, o de otro usuario, no existen para la API. */
	private Ejercicio buscarEjercicio(long id) {
		return ejercicios.findByIdAndRutinaUsuarioId(id, UsuarioActual.id())
			.filter(ejercicio -> !ejercicio.getRutina().isBorrado())
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe un ejercicio con id " + id + "."));
	}
}
