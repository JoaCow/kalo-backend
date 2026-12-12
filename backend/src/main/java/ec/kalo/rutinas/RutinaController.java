package ec.kalo.rutinas;

import java.util.List;

import jakarta.validation.Valid;

import ec.kalo.rutinas.RutinasDtos.NuevaRutina;
import ec.kalo.rutinas.RutinasDtos.RutinaRespuesta;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void borrar(@PathVariable long id) {
		servicio.borrar(id);
	}
}
