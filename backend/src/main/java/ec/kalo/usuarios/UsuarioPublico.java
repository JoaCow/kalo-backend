package ec.kalo.usuarios;

/** Lo que se puede mostrar de un usuario (nunca su contraseña). Es parte de la API del módulo. */
public record UsuarioPublico(long id, String nombreUsuario, String rol) {
}
