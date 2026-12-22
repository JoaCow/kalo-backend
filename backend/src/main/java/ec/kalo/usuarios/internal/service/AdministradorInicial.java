package ec.kalo.usuarios.internal.service;

import ec.kalo.compartido.DireccionDelServidor;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.usuarios.internal.dto.UsuariosDtos;
import ec.kalo.usuarios.internal.entity.Usuario;
import ec.kalo.usuarios.internal.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, convierte al usuario 1 ("principal", el de los datos de Joaquín) en el administrador, con
 * {@code KALO_ADMIN_USUARIO} y {@code KALO_ADMIN_CLAVE}. Solo si todavía no tiene contraseña: después no lo toca.
 * Sus datos se conservan, porque solo cambian el nombre y la contraseña. La clave nunca va al log.
 */
@Component
class AdministradorInicial implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);

	private final UsuarioRepository repositorio;
	private final PasswordEncoder contrasenas;
	private final String usuario;
	private final String clave;
	private final String direccion;

	AdministradorInicial(UsuarioRepository repositorio, PasswordEncoder contrasenas,
			@Value("${KALO_ADMIN_USUARIO:}") String usuario, @Value("${KALO_ADMIN_CLAVE:}") String clave,
			@Value("${server.address:}") String direccion) {
		this.repositorio = repositorio;
		this.contrasenas = contrasenas;
		this.usuario = usuario;
		this.clave = clave;
		this.direccion = direccion;
	}

	/** Fuera de esta Mac no arranca sin administrador: nadie podría administrar Kalo. */
	@Override
	public void run(ApplicationArguments argumentos) {
		if (yaTieneContrasena()) {
			return;
		}
		if (usuario.isBlank() || clave.isEmpty()) {
			if (!DireccionDelServidor.esSoloEstaMac(direccion)) {
				throw new IllegalStateException("Kalo escucha en «" + direccion + "» sin administrador: arráncalo una vez "
						+ "con KALO_ADMIN_USUARIO y KALO_ADMIN_CLAVE (ver «Seguridad» en el README).");
			}
			log.warn("Sin KALO_ADMIN_USUARIO y KALO_ADMIN_CLAVE: todavía nadie puede iniciar sesión como administrador.");
			return;
		}
		crearSiFalta(usuario, clave);
	}

	/**
	 * Le pone nombre y contraseña al usuario 1 si todavía no tiene contraseña; si ya la tiene, no hace nada. Devuelve
	 * si lo cambió.
	 */
	boolean crearSiFalta(String nombreUsuario, String contrasena) {
		Usuario principal = repositorio.findById(UsuarioActual.PRINCIPAL)
			.orElseThrow(() -> new IllegalStateException("Falta el usuario 1: schema.sql debería haberlo creado."));
		if (principal.tieneContrasena()) {
			return false;
		}
		String nombre = UsuariosDtos.normalizarNombre(nombreUsuario);
		if (!nombre.matches(UsuariosDtos.PATRON_NOMBRE)) {
			throw new IllegalStateException("KALO_ADMIN_USUARIO no es válido. " + UsuariosDtos.NOMBRE_INVALIDO);
		}
		int bytes = UsuariosDtos.bytes(contrasena);
		if (bytes < UsuariosDtos.BYTES_MINIMOS_CONTRASENA || bytes > UsuariosDtos.BYTES_MAXIMOS_CONTRASENA) {
			throw new IllegalStateException("KALO_ADMIN_CLAVE no es válida. " + UsuariosDtos.CONTRASENA_INVALIDA);
		}
		repositorio.findByNombreUsuario(nombre)
			.filter(otro -> !otro.getId().equals(principal.getId()))
			.ifPresent(otro -> {
				throw new IllegalStateException("Ya existe otro usuario llamado «" + nombre + "»: elige otro nombre "
						+ "para el administrador.");
			});
		principal.ponerCredenciales(nombre, contrasenas.encode(contrasena));
		repositorio.save(principal);
		log.info("El usuario 1 ya es el administrador «{}», con sus datos de siempre.", nombre);
		return true;
	}

	private boolean yaTieneContrasena() {
		return repositorio.findById(UsuarioActual.PRINCIPAL).map(Usuario::tieneContrasena).orElse(false);
	}
}
