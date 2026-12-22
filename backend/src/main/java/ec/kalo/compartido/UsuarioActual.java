package ec.kalo.compartido;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * El único lugar que dice de qué usuario son los datos: el del token de la petición (su {@code sub} es el id). Todas
 * las consultas y escrituras se filtran con él, así un usuario nunca ve ni toca los datos de otro.
 */
public final class UsuarioActual {

	/** El usuario 1, "principal", creado por schema.sql: es el de Joaquín, con sus datos de antes del login. */
	public static final long PRINCIPAL = 1;

	private UsuarioActual() {
	}

	/** El id del usuario del token. Sin token no se llega hasta aquí: la seguridad responde 401 antes. */
	public static long id() {
		Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
		if (autenticacion == null || !autenticacion.isAuthenticated()
				|| autenticacion instanceof AnonymousAuthenticationToken) {
			throw new IllegalStateException("No hay un usuario autenticado en esta petición.");
		}
		return Long.parseLong(autenticacion.getName());
	}
}
