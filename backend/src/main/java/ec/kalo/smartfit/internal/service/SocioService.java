package ec.kalo.smartfit.internal.service;

import java.util.Map;

import ec.kalo.smartfit.internal.dto.SmartfitDtos.FilaSocio;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ResultadoDeFila;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.SocioRespuesta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Los socios: la única validación de una fila (la usa toda entrada de socios) y la búsqueda del administrador. */
public interface SocioService {

	/** Valida una fila contra las reglas y las sedes que existen ({@code sedes}: código → id). */
	ResultadoDeFila validar(FilaSocio fila, Map<String, Long> sedes);

	/** Busca por cédula (10 dígitos) o por el comienzo del nombre; sin texto, todos. Ordenados por nombre. */
	Page<SocioRespuesta> buscar(String texto, Pageable pagina);
}
