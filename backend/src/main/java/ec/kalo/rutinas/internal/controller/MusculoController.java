package ec.kalo.rutinas.internal.controller;

import java.util.List;

import ec.kalo.rutinas.internal.dto.RutinasDtos.MusculoRespuesta;
import ec.kalo.rutinas.internal.service.MusculoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** El catálogo de músculos para el mapa muscular. */
@RestController
@RequestMapping("/api/v1/musculos")
class MusculoController {

	private final MusculoService servicio;

	MusculoController(MusculoService servicio) {
		this.servicio = servicio;
	}

	@GetMapping
	List<MusculoRespuesta> listar() {
		return servicio.listar();
	}
}
