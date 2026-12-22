package ec.kalo.usuarios.internal.mapper;

import ec.kalo.usuarios.UsuarioPublico;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.UsuarioAdministrado;
import ec.kalo.usuarios.internal.entity.Usuario;

/** Convierte la entidad {@link Usuario} en lo que se puede mostrar (nunca la contraseña). */
public final class UsuarioMapper {

	private UsuarioMapper() {
	}

	public static UsuarioPublico aPublico(Usuario usuario) {
		return new UsuarioPublico(usuario.getId(), usuario.getNombreUsuario(), usuario.getRol());
	}

	public static UsuarioAdministrado aAdministrado(Usuario usuario) {
		return new UsuarioAdministrado(usuario.getId(), usuario.getNombreUsuario(), usuario.getRol(),
				usuario.getCreadoEn());
	}
}
