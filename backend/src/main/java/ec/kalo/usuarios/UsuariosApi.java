package ec.kalo.usuarios;

import java.util.Optional;

/** La única puerta del módulo de usuarios para los demás módulos. */
public interface UsuariosApi {

	/** El usuario con ese id, o vacío si no existe. */
	Optional<UsuarioPublico> buscar(long id);
}
