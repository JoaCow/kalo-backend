package ec.kalo.registro.internal.controller;

import java.time.LocalDate;

import jakarta.validation.Valid;

import ec.kalo.compartido.Paginacion;
import ec.kalo.registro.internal.dto.ComidaDtos.ComidaRespuesta;
import ec.kalo.registro.internal.dto.ComidaDtos.NuevaComida;
import ec.kalo.registro.internal.dto.ComidaDtos.ResumenDelDia;
import ec.kalo.registro.internal.service.ComidaService;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Solo traduce HTTP ↔ DTO; las reglas están en {@link ComidaService}. */
@RestController
@RequestMapping("/api/v1/comidas")
class ComidaController {

	private static final Sort MAS_RECIENTES_PRIMERO = Sort.by(Sort.Order.desc("consumidaEn"), Sort.Order.desc("id"));

	private final ComidaService servicio;

	ComidaController(ComidaService servicio) {
		this.servicio = servicio;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	ComidaRespuesta registrar(@Valid @RequestBody NuevaComida datos) {
		return servicio.registrar(datos);
	}

	/**
	 * Sin {@code pagina} ni {@code tamano}: comidas y total de un día ({@code ?fecha=2026-12-03}; sin fecha, el de
	 * hoy), como siempre. Con alguno de los dos: una página de comidas (de ese día, si viene {@code fecha}), de la
	 * más reciente a la más antigua, con el total en {@code X-Total-Count}.
	 */
	@GetMapping
	ResponseEntity<?> listar(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		if (!Paginacion.pedida(pagina, tamano)) {
			ResumenDelDia resumen = servicio.resumenDe(fecha != null ? fecha : LocalDate.now());
			return ResponseEntity.ok(resumen);
		}
		return Paginacion.respuesta(servicio.pagina(fecha, Paginacion.pedir(pagina, tamano, MAS_RECIENTES_PRIMERO)));
	}

	@PutMapping("/{id}")
	ComidaRespuesta editar(@PathVariable long id, @Valid @RequestBody NuevaComida datos) {
		return servicio.editar(id, datos);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void borrar(@PathVariable long id) {
		servicio.borrar(id);
	}
}
