package ec.kalo.rutinas;

import jakarta.validation.Valid;

import ec.kalo.rutinas.RutinasDtos.NuevaSerie;
import ec.kalo.rutinas.RutinasDtos.ProgresoRespuesta;
import ec.kalo.rutinas.RutinasDtos.SerieRespuesta;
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
@RequestMapping("/api/v1")
class ProgresoController {

	private final ProgresoService servicio;

	ProgresoController(ProgresoService servicio) {
		this.servicio = servicio;
	}

	@PostMapping("/ejercicios/{id}/series")
	@ResponseStatus(HttpStatus.CREATED)
	SerieRespuesta anotar(@PathVariable long id, @Valid @RequestBody NuevaSerie datos) {
		return servicio.anotar(id, datos);
	}

	@GetMapping("/ejercicios/{id}/progreso")
	ProgresoRespuesta progreso(@PathVariable long id) {
		return servicio.progresoDe(id);
	}

	@DeleteMapping("/series/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void borrarSerie(@PathVariable long id) {
		servicio.borrarSerie(id);
	}
}
