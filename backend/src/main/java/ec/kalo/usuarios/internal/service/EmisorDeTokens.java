package ec.kalo.usuarios.internal.service;

import java.time.Duration;
import java.time.Instant;

import ec.kalo.compartido.ClaimsDelToken;
import ec.kalo.usuarios.internal.dto.UsuariosDtos.Sesion;
import ec.kalo.usuarios.internal.entity.Usuario;
import ec.kalo.usuarios.internal.mapper.UsuarioMapper;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/**
 * Firma los tokens (JWT, HS256) con el secreto de {@code KALO_JWT_SECRETO}. Claims: {@code sub} (id del usuario),
 * {@code nombre}, {@code rol}, {@code iat} y {@code exp}.
 */
@Component
class EmisorDeTokens {

	/**
	 * 7 días: recomendación del orquestador para una app móvil, que no debería pedir la contraseña a cada rato. No hay
	 * tokens de renovación: al vencer, se vuelve a iniciar sesión.
	 */
	static final Duration DURACION = Duration.ofDays(7);

	private final JwtEncoder codificador;

	EmisorDeTokens(JwtEncoder codificador) {
		this.codificador = codificador;
	}

	Sesion emitir(Usuario usuario) {
		Instant ahora = Instant.now();
		Instant vence = ahora.plus(DURACION);
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(String.valueOf(usuario.getId()))
			.claim(ClaimsDelToken.NOMBRE, usuario.getNombreUsuario())
			.claim(ClaimsDelToken.ROL, usuario.getRol())
			.issuedAt(ahora)
			.expiresAt(vence)
			.build();
		String token = codificador
			.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
			.getTokenValue();
		return new Sesion(token, vence, UsuarioMapper.aPublico(usuario));
	}
}
