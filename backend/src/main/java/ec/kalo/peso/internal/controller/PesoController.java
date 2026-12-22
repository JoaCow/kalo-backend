package ec.kalo.peso.internal.controller;

import java.util.List;

import jakarta.validation.Valid;

import ec.kalo.compartido.Paginacion;
import ec.kalo.peso.internal.dto.PesoDtos.NuevoPeso;
import ec.kalo.peso.internal.dto.PesoDtos.PesoRespuesta;
import ec.kalo.peso.internal.service.PesoService;
import org.springframework.data.domain.Sort;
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

/** Solo traduce HTTP ↔ DTO; las reglas están en {@link PesoService}. */
@RestController
@RequestMapping("/api/v1/pesos")
class PesoController {

	private static final Sort MAS_RECIENTES_PRIMERO = Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id"));

	private final PesoService servicio;

	PesoController(PesoService servicio) {
		this.servicio = servicio;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	PesoRespuesta registrar(@Valid @RequestBody NuevoPeso datos) {
		return servicio.registrar(datos);
	}

	/**
	 * Sin {@code pagina} ni {@code tamano}: todo el historial, como siempre. Con alguno de los dos: una página, del
	 * más reciente al más antiguo, con el total en {@code X-Total-Count}.
	 */
	@GetMapping
	ResponseEntity<List<PesoRespuesta>> historial(@RequestParam(required = false) Integer pagina,
			@RequestParam(required = false) Integer tamano) {
		if (!Paginacion.pedida(pagina, tamano)) {
			return ResponseEntity.ok(servicio.historial());
		}
		return Paginacion.respuesta(servicio.pagina(Paginacion.pedir(pagina, tamano, MAS_RECIENTES_PRIMERO)));
	}

	@PutMapping("/{id}")
	PesoRespuesta editar(@PathVariable long id, @Valid @RequestBody NuevoPeso datos) {
		return servicio.editar(id, datos);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void borrar(@PathVariable long id) {
		servicio.borrar(id);
	}
}
