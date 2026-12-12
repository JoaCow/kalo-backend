package ec.kalo.sincronizacion;

import jakarta.validation.Valid;

import ec.kalo.sincronizacion.SincronizacionDtos.PeticionSincronizacion;
import ec.kalo.sincronizacion.SincronizacionDtos.RespuestaSincronizacion;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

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
