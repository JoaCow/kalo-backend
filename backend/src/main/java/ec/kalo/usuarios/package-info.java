/**
 * Usuarios y login: registro, inicio de sesión con token (JWT), el administrador inicial y la lista de usuarios para
 * el administrador. Otros módulos solo pueden usar {@link ec.kalo.usuarios.UsuariosApi} y
 * {@link ec.kalo.usuarios.UsuarioPublico}; todo lo de {@code internal} es privado del módulo.
 */
@ApplicationModule(displayName = "Usuarios", allowedDependencies = "compartido")
package ec.kalo.usuarios;

import org.springframework.modulith.ApplicationModule;
