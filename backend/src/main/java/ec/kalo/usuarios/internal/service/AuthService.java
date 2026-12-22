package ec.kalo.usuarios.internal.service;

import ec.kalo.usuarios.UsuarioPublico;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.InicioDeSesion;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.Registro;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.Sesion;

/** Registro e inicio de sesión, para el controlador. No sabe nada de HTTP. */
public interface AuthService {

	/** Crea un usuario con el rol USUARIO y le da su token. 409 si el nombre ya existe. */
	Sesion registrar(Registro datos);

	/**
	 * Revisa usuario y contraseña. Si fallan, siempre {@link CredencialesInvalidasException}; con demasiados fallos
	 * seguidos, {@link DemasiadosIntentosException}.
	 */
	Sesion iniciarSesion(InicioDeSesion datos, String ip);

	/** El usuario del token de esta petición. */
	UsuarioPublico yo();
}
