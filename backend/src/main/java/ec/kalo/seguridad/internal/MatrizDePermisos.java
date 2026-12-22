package ec.kalo.seguridad.internal;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/**
 * Quién puede entrar a cada ruta. Es la misma tabla del README ("Seguridad"); si cambia una, cambia la otra.
 *
 * <pre>
 * Ruta                                   Sin token   USUARIO              ADMIN
 * POST /api/v1/auth/registro             sí          sí                   sí
 * POST /api/v1/auth/login                sí          sí                   sí
 * /api/v1/admin/**                       401         403                  sí
 * /ws/** (SOAP de SmartFit)              sí*         sí*                  sí*
 * Todo lo demás (incluido /auth/yo)      401         sí, solo sus datos   sí, solo sus datos
 * </pre>
 *
 * "Solo sus datos" no lo decide esta tabla sino cada módulo, que filtra todo por el usuario del token.
 * (*) El SOAP de SmartFit queda fuera del JWT: lo usa un sistema externo, no una persona, y cada mensaje trae su
 * propia credencial en el encabezado SOAP, que revisa el módulo smartfit (sin ella, SOAP Fault).
 */
final class MatrizDePermisos {

	static final String REGISTRO = "/api/v1/auth/registro";
	static final String LOGIN = "/api/v1/auth/login";
	static final String ADMINISTRACION = "/api/v1/admin/**";
	static final String SOAP_SMARTFIT = "/ws/**";
	static final String ROL_ADMIN = "ADMIN";

	private MatrizDePermisos() {
	}

	static void aplicar(
			AuthorizeHttpRequestsConfigurer<org.springframework.security.config.annotation.web.builders.HttpSecurity>.AuthorizationManagerRequestMatcherRegistry rutas) {
		rutas.requestMatchers(HttpMethod.POST, REGISTRO, LOGIN).permitAll()
			// La página de error interna de Spring: sin esto, un error ya respondido se volvería un 401.
			.requestMatchers("/error").permitAll()
			.requestMatchers(SOAP_SMARTFIT).permitAll()
			.requestMatchers(ADMINISTRACION).hasRole(ROL_ADMIN)
			.anyRequest().authenticated();
	}
}
