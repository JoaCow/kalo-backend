package ec.kalo.rutinas;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.rutinas.RutinasDtos.NuevaRutina;
import ec.kalo.rutinas.RutinasDtos.RutinaRespuesta;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de negocio de las rutinas. No sabe nada de HTTP. */
@Service
class RutinaService {

	private final RutinaRepository repositorio;

	RutinaService(RutinaRepository repositorio) {
		this.repositorio = repositorio;
	}

	/** Ordena en Java: en esta Mac, PostgreSQL pone las minúsculas y las tildes al final. */
	@Transactional(readOnly = true)
	List<RutinaRespuesta> listar() {
		Collator alfabeto = Collator.getInstance(Locale.of("es"));
		return repositorio.findByBorradoFalse()
			.stream()
			.sorted(Comparator.comparing(Rutina::getNombre, alfabeto).thenComparing(Rutina::getId))
			.map(RutinaRespuesta::desde)
			.toList();
	}

	@Transactional
	RutinaRespuesta crear(NuevaRutina datos) {
		Rutina rutina = new Rutina(datos.nombre());
		datos.ejercicios().forEach(e -> rutina.agregarEjercicio(e.nombre(), e.series(), e.repeticiones()));
		return RutinaRespuesta.desde(repositorio.save(rutina));
	}

	/** Marca la rutina como borrada; las series anotadas se conservan. */
	@Transactional
	void borrar(long id) {
		repositorio.findByIdAndBorradoFalse(id)
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe una rutina con id " + id + "."))
			.borrar();
	}
}
