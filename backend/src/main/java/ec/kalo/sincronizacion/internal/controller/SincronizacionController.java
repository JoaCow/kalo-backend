package ec.kalo.sincronizacion.internal.controller;

import jakarta.validation.Valid;

import ec.kalo.sincronizacion.SincronizacionDtos.RespuestaSincronizacion;
import ec.kalo.sincronizacion.internal.dto.PeticionesDtos.PeticionSincronizacion;
import ec.kalo.sincronizacion.internal.service.SincronizacionService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Solo traduce HTTP ↔ DTO; la sincronización está en {@link SincronizacionService}. */
@RestController
class SincronizacionController {

	private final SincronizacionService servicio;

	SincronizacionController(SincronizacionService servicio) {
		this.servicio = servicio;
	}

	@PostMapping("/api/v1/sincronizacion")
	RespuestaSincronizacion sincronizar(@Valid @RequestBody PeticionSincronizacion peticion) {
		return servicio.sincronizar(peticion.desde(), peticion.cambios());
	}
}
