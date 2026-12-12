package ec.kalo.seguridad;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Exige {@code Authorization: Bearer <clave>} en todas las peticiones. Va como filtro, antes de Spring MVC,
 * para que el 401 salga igual exista o no la ruta. La clave nunca se escribe en el log ni en los errores.
 */
@Component
class FiltroDeClave extends OncePerRequestFilter {

	static final int LONGITUD_MINIMA = 32;
	private static final String ESQUEMA = "Bearer ";
	/** Mismo formato que las respuestas de {@code ManejadorDeErrores} (Problem Details). */
	private static final String RESPUESTA_401 = """
			{"title":"Unauthorized","status":401,"detail":"Falta la clave del servidor o no es correcta."}""";

	private static final Logger log = LoggerFactory.getLogger(FiltroDeClave.class);

	/** {@code null} si no hay clave, cosa que solo se permite cuando el servidor escucha únicamente en esta Mac. */
	private final byte[] clave;

	FiltroDeClave(@Value("${KALO_CLAVE:}") String clave, @Value("${server.address:}") String direccion) {
		if (clave.isEmpty()) {
			if (!esSoloEstaMac(direccion)) {
				throw new IllegalStateException("Kalo escucha en «" + direccion + "» sin clave: cualquiera en esa red "
						+ "podría leer y borrar tus datos. Arráncalo con KALO_CLAVE (al menos " + LONGITUD_MINIMA
						+ " caracteres; ver «Clave del servidor» en el README) o sin KALO_DIRECCION.");
			}
			log.info("Sin KALO_CLAVE: la API no pide clave porque solo escucha en esta Mac.");
			this.clave = null;
			return;
		}
		if (clave.length() < LONGITUD_MINIMA) {
			throw new IllegalStateException("KALO_CLAVE es demasiado corta: debe tener al menos " + LONGITUD_MINIMA
					+ " caracteres.");
		}
		this.clave = clave.getBytes(StandardCharsets.UTF_8);
	}

	/** Si la dirección falta o no se puede resolver, se asume lo más peligroso: que escucha en la red. */
	private static boolean esSoloEstaMac(String direccion) {
		if (direccion.isBlank()) {
			return false;
		}
		try {
			return InetAddress.getByName(direccion).isLoopbackAddress();
		}
		catch (UnknownHostException noExiste) {
			return false;
		}
	}

	@Override
	protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
			throws ServletException, IOException {
		if (clave == null || tieneLaClave(peticion)) {
			cadena.doFilter(peticion, respuesta);
			return;
		}
		log.warn("Petición rechazada sin una clave válida, desde {}", peticion.getRemoteAddr());
		respuesta.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		respuesta.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
		respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		respuesta.setCharacterEncoding(StandardCharsets.UTF_8);
		respuesta.getWriter().write(RESPUESTA_401);
	}

	/** Compara en tiempo constante, para que no se pueda adivinar la clave midiendo cuánto tarda la respuesta. */
	private boolean tieneLaClave(HttpServletRequest peticion) {
		String cabecera = peticion.getHeader(HttpHeaders.AUTHORIZATION);
		if (cabecera == null || !cabecera.regionMatches(true, 0, ESQUEMA, 0, ESQUEMA.length())) {
			return false;
		}
		byte[] recibida = cabecera.substring(ESQUEMA.length()).getBytes(StandardCharsets.UTF_8);
		return MessageDigest.isEqual(clave, recibida);
	}
}
