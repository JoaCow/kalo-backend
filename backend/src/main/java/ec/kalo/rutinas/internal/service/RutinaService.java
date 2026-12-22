package ec.kalo.rutinas.internal.service;

import java.util.List;

import ec.kalo.rutinas.internal.dto.RutinasDtos.NuevaRutina;
import ec.kalo.rutinas.internal.dto.RutinasDtos.RutinaRespuesta;

/** Reglas de negocio de las rutinas, para el controlador. No sabe nada de HTTP. */
public interface RutinaService {

	/** Las rutinas no borradas, por nombre (orden alfabético del español) y después por id. */
	List<RutinaRespuesta> listar();

	RutinaRespuesta crear(NuevaRutina datos);

	/**
	 * Reemplaza la rutina completa. Los ejercicios con el mismo nombre que uno que ya tenía conservan su id (y su
	 * progreso); los que no vienen se quitan. 404 si no existe o está borrada.
	 */
	RutinaRespuesta editar(long id, NuevaRutina datos);

	/** Marca la rutina como borrada; las series anotadas se conservan. */
	void borrar(long id);
}
