package ec.kalo.rutinas.internal.service;

import java.util.List;
import java.util.Set;

import ec.kalo.rutinas.internal.dto.RutinasDtos.MusculoRespuesta;

/** El catálogo fijo de músculos, solo de lectura. */
public interface MusculoService {

	/** Ordenados por nombre, con el orden alfabético del español. */
	List<MusculoRespuesta> listar();

	/** Los códigos que existen, por ejemplo "pecho" o "cuadriceps". */
	Set<String> codigos();
}
