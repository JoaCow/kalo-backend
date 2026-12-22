package ec.kalo;

import java.time.Instant;
import java.util.List;

import ec.kalo.compartido.ClaimsDelToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

/** Ayudas de los tests para el login: tokens firmados con el secreto de prueba y un usuario en el contexto. */
public final class TokensDePrueba {

	/** El secreto de los tests (32 bytes o más); nunca el real. */
	public static final String SECRETO = "secreto-de-prueba-de-los-tests-de-kalo-0123456789";

	private TokensDePrueba() {
	}

	/** Un token como el que emite el backend, con el vencimiento que se pida (puede estar en el pasado). */
	public static String token(JwtEncoder codificador, long id, String nombre, String rol, Instant emitido, Instant vence) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(String.valueOf(id))
			.claim(ClaimsDelToken.NOMBRE, nombre)
			.claim(ClaimsDelToken.ROL, rol)
			.issuedAt(emitido)
			.expiresAt(vence)
			.build();
		return codificador.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
			.getTokenValue();
	}

	/** Para los tests unitarios de servicios: hace como si la petición viniera con el token de ese usuario. */
	public static void comoUsuario(long id) {
		SecurityContextHolder.getContext()
			.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(String.valueOf(id), null, List.of()));
	}

	public static void sinUsuario() {
		SecurityContextHolder.clearContext();
	}
}
