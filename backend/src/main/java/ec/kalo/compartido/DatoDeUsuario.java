package ec.kalo.compartido;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;

/**
 * Base de las entidades que pertenecen a un usuario: les agrega la columna {@code usuario_id}. Se asigna al
 * insertar, con {@link UsuarioActual}, y nunca cambia.
 */
@MappedSuperclass
public abstract class DatoDeUsuario {

	@Column(name = "usuario_id", nullable = false, updatable = false)
	private long usuarioId;

	@PrePersist
	private void asignarUsuario() {
		usuarioId = UsuarioActual.id();
	}
}
