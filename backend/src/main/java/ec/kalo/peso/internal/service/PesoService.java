package ec.kalo.peso.internal.service;

import java.util.List;

import ec.kalo.peso.internal.dto.PesoDtos.NuevoPeso;
import ec.kalo.peso.internal.dto.PesoDtos.PesoRespuesta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Reglas de negocio del historial de peso, para el controlador. No sabe nada de HTTP. */
public interface PesoService {

	PesoRespuesta registrar(NuevoPeso datos);

	List<PesoRespuesta> historial();

	/** Una página del historial, en el orden que diga {@code pagina}. */
	Page<PesoRespuesta> pagina(Pageable pagina);

	/** Reemplaza el peso y la fecha; 404 si no existe o está borrado. */
	PesoRespuesta editar(long id, NuevoPeso datos);

	void borrar(long id);
}
