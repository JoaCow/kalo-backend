package ec.kalo.rutinas.internal.controller;

import java.util.List;

import jakarta.validation.Valid;

import ec.kalo.rutinas.internal.dto.RutinasDtos.NuevaRutina;
import ec.kalo.rutinas.internal.dto.RutinasDtos.RutinaRespuesta;
import ec.kalo.rutinas.internal.service.RutinaService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Solo traduce HTTP ↔ DTO; las reglas están en {@link RutinaService}. */
@RestController
@RequestMapping("/api/v1/rutinas")
class RutinaController {

	private final RutinaService servicio;

	RutinaController(RutinaService servicio) {
		this.servicio = servicio;
	}

	@GetMapping
	List<RutinaRespuesta> listar() {
		return servicio.listar();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	RutinaRespuesta crear(@Valid @RequestBody NuevaRutina datos) {
		return servicio.crear(datos);
	}

	@PutMapping("/{id}")
	RutinaRespuesta editar(@PathVariable long id, @Valid @RequestBody NuevaRutina datos) {
		return servicio.editar(id, datos);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void borrar(@PathVariable long id) {
		servicio.borrar(id);
	}
}
