package ec.kalo.usuarios.internal.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import ec.kalo.usuarios.UsuarioPublico;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.InicioDeSesion;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.Registro;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.Sesion;
import ec.kalo.usuarios.internal.service.AuthService;
import ec.kalo.usuarios.internal.service.CredencialesInvalidasException;
import ec.kalo.usuarios.internal.service.DemasiadosIntentosException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Registro, inicio de sesión y "quién soy". Solo traduce HTTP ↔ DTO; las reglas están en {@link AuthService}. */
@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

	/** Cuántos segundos sugerir esperar tras un 429 (la ventana del límite es de 15 minutos). */
	private static final String ESPERA_SUGERIDA = "900";

	private final AuthService servicio;

	AuthController(AuthService servicio) {
		this.servicio = servicio;
	}

	@PostMapping("/registro")
	@ResponseStatus(HttpStatus.CREATED)
	Sesion registrar(@Valid @RequestBody Registro datos) {
		return servicio.registrar(datos);
	}

	/** La IP cuenta para el límite de intentos: es la de quien se conecta (no hay proxies delante). */
	@PostMapping("/login")
	Sesion iniciarSesion(@Valid @RequestBody InicioDeSesion datos, HttpServletRequest peticion) {
		return servicio.iniciarSesion(datos, peticion.getRemoteAddr());
	}

	@GetMapping("/yo")
	UsuarioPublico yo() {
		return servicio.yo();
	}

	@ExceptionHandler(CredencialesInvalidasException.class)
	ResponseEntity<ProblemDetail> credencialesInvalidas(CredencialesInvalidasException excepcion) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
			.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
			.body(ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, excepcion.getMessage()));
	}

	@ExceptionHandler(DemasiadosIntentosException.class)
	ResponseEntity<ProblemDetail> demasiadosIntentos(DemasiadosIntentosException excepcion) {
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
			.header(HttpHeaders.RETRY_AFTER, ESPERA_SUGERIDA)
			.body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, excepcion.getMessage()));
	}
}
