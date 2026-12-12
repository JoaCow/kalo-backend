package ec.kalo.rutinas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.rutinas.RutinasDtos.DiaRespuesta;
import ec.kalo.rutinas.RutinasDtos.NuevaSerie;
import ec.kalo.rutinas.RutinasDtos.ProgresoRespuesta;
import ec.kalo.rutinas.RutinasDtos.SerieRespuesta;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de negocio de las series anotadas y del progreso. No sabe nada de HTTP. */
@Service
class ProgresoService {

	private final EjercicioRepository ejercicios;
	private final SerieRealizadaRepository series;

	ProgresoService(EjercicioRepository ejercicios, SerieRealizadaRepository series) {
		this.ejercicios = ejercicios;
		this.series = series;
	}

	@Transactional
	SerieRespuesta anotar(long idEjercicio, NuevaSerie datos) {
		LocalDateTime realizadaEn = datos.realizadaEn() != null ? datos.realizadaEn() : LocalDateTime.now();
		SerieRealizada serie = new SerieRealizada(buscarEjercicio(idEjercicio), datos.kilos(), datos.repeticiones(),
				realizadaEn);
		return SerieRespuesta.desde(series.save(serie));
	}

	@Transactional(readOnly = true)
	ProgresoRespuesta progresoDe(long idEjercicio) {
		Ejercicio ejercicio = buscarEjercicio(idEjercicio);
		List<SerieRealizada> anotadas = series
			.findByEjercicioAndBorradoFalseOrderByRealizadaEnAscIdAsc(ReglasRutina.normalizar(ejercicio.getNombre()));
		// Un TreeMap al revés deja los días ordenados del más reciente al más antiguo.
		TreeMap<LocalDate, List<SerieRealizada>> porDia = anotadas.stream()
			.collect(Collectors.groupingBy(SerieRealizada::dia, () -> new TreeMap<>(Comparator.reverseOrder()),
					Collectors.toList()));
		List<SerieRealizada> ultimoDia = porDia.isEmpty() ? List.of() : porDia.firstEntry().getValue();
		return new ProgresoRespuesta(ejercicio.getNombre(), ReglasSugerencia.sugerir(ejercicio, ultimoDia),
				porDia.entrySet().stream().map(dia -> DiaRespuesta.desde(dia.getKey(), dia.getValue())).toList());
	}

	@Transactional
	void borrarSerie(long id) {
		series.findByIdAndBorradoFalse(id)
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe una serie con id " + id + "."))
			.borrar();
	}

	/** Los ejercicios de una rutina borrada ya no existen para la API. */
	private Ejercicio buscarEjercicio(long id) {
		return ejercicios.findById(id)
			.filter(ejercicio -> !ejercicio.getRutina().isBorrado())
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe un ejercicio con id " + id + "."));
	}
}
