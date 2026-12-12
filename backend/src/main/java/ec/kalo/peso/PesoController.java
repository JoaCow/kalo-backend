package ec.kalo.peso;

import java.util.List;

import jakarta.validation.Valid;

import ec.kalo.peso.PesoDtos.NuevoPeso;
import ec.kalo.peso.PesoDtos.PesoRespuesta;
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
@RequestMapping("/api/v1/pesos")
class PesoController {

	private final PesoService servicio;

	PesoController(PesoService servicio) {
		this.servicio = servicio;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	PesoRespuesta registrar(@Valid @RequestBody NuevoPeso datos) {
		return servicio.registrar(datos);
	}

	@GetMapping
	List<PesoRespuesta> historial() {
		return servicio.historial();
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void borrar(@PathVariable long id) {
		servicio.borrar(id);
	}
}
