package ec.kalo.peso;

import java.time.LocalDate;
import java.util.List;

import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.peso.PesoDtos.NuevoPeso;
import ec.kalo.peso.PesoDtos.PesoRespuesta;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de negocio del historial de peso. No sabe nada de HTTP. */
@Service
class PesoService {

	private final RegistroPesoRepository repositorio;

	PesoService(RegistroPesoRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Transactional
	PesoRespuesta registrar(NuevoPeso datos) {
		LocalDate fecha = datos.fecha() != null ? datos.fecha() : LocalDate.now();
		return PesoRespuesta.desde(repositorio.save(new RegistroPeso(datos.kilos(), fecha)));
	}

	@Transactional(readOnly = true)
	List<PesoRespuesta> historial() {
		return repositorio.findByBorradoFalseOrderByFechaDescIdDesc().stream().map(PesoRespuesta::desde).toList();
	}

	@Transactional
	void borrar(long id) {
		repositorio.findByIdAndBorradoFalse(id)
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe un registro de peso con id " + id + "."))
			.borrar();
	}
}
