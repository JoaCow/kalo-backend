package ec.kalo.usuarios.internal.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un usuario de Kalo. La contraseña se guarda solo como hash de BCrypt. */
@Entity
@Table(name = "usuarios")
public class Usuario {

	public static final String ROL_USUARIO = "USUARIO";
	public static final String ROL_ADMIN = "ADMIN";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "nombre_usuario", nullable = false, unique = true, length = 30)
	private String nombreUsuario;

	/** {@code null} mientras no tenga contraseña (el usuario 1 antes de configurar el administrador). */
	@Column(name = "password_hash", length = 100)
	private String passwordHash;

	@Column(nullable = false, length = 20)
	private String rol;

	@Column(name = "creado_en", nullable = false)
	private LocalDateTime creadoEn;

	/** Lo exige JPA. */
	protected Usuario() {
	}

	/** Un usuario que se registra: siempre con el rol USUARIO. */
	public Usuario(String nombreUsuario, String passwordHash) {
		this.nombreUsuario = nombreUsuario;
		this.passwordHash = passwordHash;
		this.rol = ROL_USUARIO;
		this.creadoEn = LocalDateTime.now();
	}

	/** Para el administrador inicial: le pone nombre y contraseña, sin tocar sus datos. */
	public void ponerCredenciales(String nombreUsuario, String passwordHash) {
		this.nombreUsuario = nombreUsuario;
		this.passwordHash = passwordHash;
	}

	public boolean tieneContrasena() {
		return passwordHash != null;
	}

	public Long getId() {
		return id;
	}

	public String getNombreUsuario() {
		return nombreUsuario;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public String getRol() {
		return rol;
	}

	public LocalDateTime getCreadoEn() {
		return creadoEn;
	}
}
