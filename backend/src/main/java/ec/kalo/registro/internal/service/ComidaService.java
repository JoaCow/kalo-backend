package ec.kalo.registro.internal.service;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import ec.kalo.registro.internal.dto.ComidaDtos.ComidaRespuesta;
import ec.kalo.registro.internal.dto.ComidaDtos.NuevaComida;
import ec.kalo.registro.internal.dto.ComidaDtos.ResumenDelDia;

/** Reglas de negocio del registro de comidas, para el controlador. No sabe nada de HTTP. */
public interface ComidaService {

	ComidaRespuesta registrar(NuevaComida datos);

	ResumenDelDia resumenDe(LocalDate fecha);

	/** Una página de las comidas (de un día, si {@code fecha} no es {@code null}), de la más reciente a la más antigua. */
	Page<ComidaRespuesta> pagina(LocalDate fecha, Pageable pagina);

	/** Reemplaza los datos de la comida; 404 si no existe o está borrada. */
	ComidaRespuesta editar(long id, NuevaComida datos);

	void borrar(long id);
}
