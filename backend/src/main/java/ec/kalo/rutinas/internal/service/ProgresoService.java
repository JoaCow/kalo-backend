package ec.kalo.rutinas.internal.service;

import ec.kalo.rutinas.internal.dto.RutinasDtos.NuevaSerie;
import ec.kalo.rutinas.internal.dto.RutinasDtos.ProgresoRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.SerieRespuesta;

/** Reglas de negocio de las series anotadas y del progreso, para el controlador. No sabe nada de HTTP. */
public interface ProgresoService {

	SerieRespuesta anotar(long idEjercicio, NuevaSerie datos);

	/** El historial por día (del más reciente al más antiguo) y la sugerencia según el último día. */
	ProgresoRespuesta progresoDe(long idEjercicio);

	void borrarSerie(long id);
}
