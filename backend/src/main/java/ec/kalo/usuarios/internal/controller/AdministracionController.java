package ec.kalo.usuarios.internal.controller;

import java.util.List;

import ec.kalo.compartido.Paginacion;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.UsuarioAdministrado;
import ec.kalo.usuarios.internal.service.AdministracionService;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rutas solo para el rol ADMIN (la matriz de permisos responde 403 a los demás). Hoy, la lista de usuarios; aquí irán
 * las cargas de SmartFit.
 */
@RestController
@RequestMapping("/api/v1/admin")
class AdministracionController {

	private static final Sort POR_ID = Sort.by("id");

	private final AdministracionService servicio;

	AdministracionController(AdministracionService servicio) {
		this.servicio = servicio;
	}

	/** Paginada siempre (por defecto, página 0 de 20), con el total en {@code X-Total-Count}. */
	@GetMapping("/usuarios")
	ResponseEntity<List<UsuarioAdministrado>> usuarios(@RequestParam(required = false) Integer pagina,
			@RequestParam(required = false) Integer tamano) {
		return Paginacion.respuesta(servicio.usuarios(Paginacion.pedir(pagina, tamano, POR_ID)));
	}
}
