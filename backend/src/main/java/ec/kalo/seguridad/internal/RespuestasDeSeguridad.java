package ec.kalo.seguridad.internal;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

/**
 * Los 401 y 403 de la seguridad, con el mismo formato que {@code ManejadorDeErrores} (Problem Details, en español).
 * Salen antes de llegar a los controladores, por eso se escriben aquí. No dicen por qué falló el token ni si la ruta
 * existe.
 */
final class RespuestasDeSeguridad {

	static final String SIN_TOKEN = "Falta el token, venció o no es válido. Inicia sesión otra vez.";
	static final String SIN_PERMISO = "No tienes permiso para esta acción.";

	private RespuestasDeSeguridad() {
	}

	static AuthenticationEntryPoint noAutenticado() {
		return (peticion, respuesta, error) -> {
			respuesta.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
			escribir(respuesta, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", SIN_TOKEN);
		};
	}

	static AccessDeniedHandler sinPermiso() {
		return (peticion, respuesta, error) -> escribir(respuesta, HttpServletResponse.SC_FORBIDDEN, "Forbidden",
				SIN_PERMISO);
	}

	private static void escribir(HttpServletResponse respuesta, int estado, String titulo, String detalle)
			throws IOException {
		respuesta.setStatus(estado);
		respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		respuesta.setCharacterEncoding("UTF-8");
		respuesta.getWriter().write("{\"title\":\"" + titulo + "\",\"status\":" + estado + ",\"detail\":\"" + detalle + "\"}");
	}
}
