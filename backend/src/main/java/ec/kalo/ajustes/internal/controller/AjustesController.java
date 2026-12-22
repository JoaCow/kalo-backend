package ec.kalo.ajustes.internal.controller;

import jakarta.validation.Valid;

import ec.kalo.ajustes.AjustesSincronizados;
import ec.kalo.ajustes.internal.service.AjustesService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Los ajustes del usuario fuera de la sincronización, con el mismo JSON y las mismas reglas. Solo traduce
 * HTTP ↔ DTO; las reglas están en {@link AjustesService}.
 */
@RestController
@RequestMapping("/api/v1/ajustes")
class AjustesController {

	private final AjustesService servicio;

	AjustesController(AjustesService servicio) {
		this.servicio = servicio;
	}

	/** 404 si nunca se guardaron: no inventa unos por defecto. */
	@GetMapping
	AjustesSincronizados obtener() {
		return servicio.obtener();
	}

	/** Gana el {@code modificadoEn} más reciente: devuelve los ajustes que quedaron guardados. */
	@PutMapping
	AjustesSincronizados guardar(@Valid @RequestBody AjustesSincronizados ajustes) {
		return servicio.guardar(ajustes);
	}
}
