package ec.kalo.registro;

import java.time.LocalDate;

import jakarta.validation.Valid;

import ec.kalo.registro.ComidaDtos.ComidaRespuesta;
import ec.kalo.registro.ComidaDtos.NuevaComida;
import ec.kalo.registro.ComidaDtos.ResumenDelDia;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/comidas")
class ComidaController {

	private final ComidaService servicio;

	ComidaController(ComidaService servicio) {
		this.servicio = servicio;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	ComidaRespuesta registrar(@Valid @RequestBody NuevaComida datos) {
		return servicio.registrar(datos);
	}

	/** Comidas y total de un día ({@code ?fecha=2026-12-03}); sin fecha, el de hoy. */
	@GetMapping
	ResumenDelDia delDia(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
		return servicio.resumenDe(fecha != null ? fecha : LocalDate.now());
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void borrar(@PathVariable long id) {
		servicio.borrar(id);
	}
}
