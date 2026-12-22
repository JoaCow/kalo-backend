package ec.kalo.usuarios.internal.service;

import java.util.Optional;

import ec.kalo.compartido.ConflictoException;
import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.usuarios.UsuarioPublico;
import ec.kalo.usuarios.UsuariosApi;
import ec.kalo.usuarios.internal.dto.UsuariosDtos;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.InicioDeSesion;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.Registro;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.Sesion;
import ec.kalo.usuarios.internal.entity.Usuario;
import ec.kalo.usuarios.internal.mapper.UsuarioMapper;
import ec.kalo.usuarios.internal.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** El servicio del módulo: atiende al controlador de login y es también la puerta {@link UsuariosApi}. */
@Service
class AuthServiceImpl implements AuthService, UsuariosApi {

	static final String NOMBRE_OCUPADO = "Ese nombre de usuario ya está en uso.";

	private final UsuarioRepository repositorio;
	private final PasswordEncoder contrasenas;
	private final EmisorDeTokens tokens;
	private final LimiteDeIntentos limite;
	/**
	 * Si el usuario no existe se compara contra este hash, así la respuesta tarda lo mismo que con una contraseña
	 * mala y el tiempo no revela qué usuarios existen.
	 */
	private final String hashFicticio;

	AuthServiceImpl(UsuarioRepository repositorio, PasswordEncoder contrasenas, EmisorDeTokens tokens,
			LimiteDeIntentos limite) {
		this.repositorio = repositorio;
		this.contrasenas = contrasenas;
		this.tokens = tokens;
		this.limite = limite;
		this.hashFicticio = contrasenas.encode("contraseña-que-nadie-tiene");
	}

	@Override
	@Transactional
	public Sesion registrar(Registro datos) {
		String nombre = UsuariosDtos.normalizarNombre(datos.nombreUsuario());
		if (repositorio.existsByNombreUsuario(nombre)) {
			throw new ConflictoException(NOMBRE_OCUPADO);
		}
		return tokens.emitir(repositorio.save(new Usuario(nombre, contrasenas.encode(datos.contrasena()))));
	}

	@Override
	@Transactional(readOnly = true)
	public Sesion iniciarSesion(InicioDeSesion datos, String ip) {
		String nombre = UsuariosDtos.normalizarNombre(datos.nombreUsuario());
		String porUsuario = "usuario:" + nombre;
		String porIp = "ip:" + ip;
		if (limite.bloqueado(porUsuario, porIp)) {
			throw new DemasiadosIntentosException();
		}
		Optional<Usuario> usuario = repositorio.findByNombreUsuario(nombre);
		if (!contrasenaCorrecta(datos.contrasena(), usuario.map(Usuario::getPasswordHash).orElse(null))) {
			limite.registrarFallo(porUsuario, porIp);
			throw new CredencialesInvalidasException();
		}
		limite.olvidar(porUsuario);
		return tokens.emitir(usuario.get());
	}

	@Override
	@Transactional(readOnly = true)
	public UsuarioPublico yo() {
		return buscar(UsuarioActual.id())
			.orElseThrow(() -> new RecursoNoEncontradoException("El usuario del token ya no existe."));
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<UsuarioPublico> buscar(long id) {
		return repositorio.findById(id).map(UsuarioMapper::aPublico);
	}

	/**
	 * Siempre corre BCrypt una vez, exista o no el usuario (y aunque la contraseña no tenga un largo posible), para que
	 * todos los fallos tarden parecido. Se compara con {@code matches}, nunca con {@code equals}.
	 */
	private boolean contrasenaCorrecta(String contrasena, String hash) {
		boolean largoPosible = UsuariosDtos.bytes(contrasena) <= UsuariosDtos.BYTES_MAXIMOS_CONTRASENA;
		boolean coincide = contrasenas.matches(largoPosible ? contrasena : "", hash != null ? hash : hashFicticio);
		return hash != null && largoPosible && coincide;
	}
}
