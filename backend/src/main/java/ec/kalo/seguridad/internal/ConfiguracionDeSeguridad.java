package ec.kalo.seguridad.internal;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import ec.kalo.compartido.ClaimsDelToken;
import ec.kalo.compartido.DireccionDelServidor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security sin sesiones: cada petición trae su token (JWT firmado con HS256) y se valida sola. Sin login por
 * formulario, sin HTTP Basic y sin cookies. Mezclar sesión y token es justo lo que permite CVE-2026-59458, por eso
 * no hay sesión en ningún caso.
 */
@Configuration
class ConfiguracionDeSeguridad {

	/** HS256 necesita una clave de al menos 256 bits. */
	static final int BYTES_MINIMOS_DEL_SECRETO = 32;

	private static final Logger log = LoggerFactory.getLogger(ConfiguracionDeSeguridad.class);

	private final SecretKey secreto;

	/**
	 * Sin {@code KALO_JWT_SECRETO} solo arranca si escucha únicamente en esta Mac, con un secreto al azar (los tokens
	 * dejan de valer al reiniciar). En la red del Wi-Fi no arranca: cualquiera podría firmar tokens. El secreto nunca
	 * va al log.
	 */
	ConfiguracionDeSeguridad(@Value("${KALO_JWT_SECRETO:}") String secreto, @Value("${server.address:}") String direccion) {
		byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
		if (bytes.length == 0) {
			if (!DireccionDelServidor.esSoloEstaMac(direccion)) {
				throw new IllegalStateException("Kalo escucha en «" + direccion + "» sin KALO_JWT_SECRETO: arráncalo con "
						+ "un secreto de al menos " + BYTES_MINIMOS_DEL_SECRETO + " bytes (ver «Seguridad» en el README) "
						+ "o sin KALO_DIRECCION.");
			}
			log.info("Sin KALO_JWT_SECRETO: se usa un secreto al azar; los tokens dejan de valer al reiniciar.");
			bytes = new byte[BYTES_MINIMOS_DEL_SECRETO];
			new SecureRandom().nextBytes(bytes);
		}
		else if (bytes.length < BYTES_MINIMOS_DEL_SECRETO) {
			throw new IllegalStateException("KALO_JWT_SECRETO es demasiado corto: debe tener al menos "
					+ BYTES_MINIMOS_DEL_SECRETO + " bytes.");
		}
		this.secreto = new SecretKeySpec(bytes, "HmacSHA256");
	}

	@Bean
	SecurityFilterChain cadenaDeSeguridad(HttpSecurity http) throws Exception {
		http
			// CSRF ataca con las cookies que el navegador manda solo; aquí no hay cookies ni sesión, el token va a mano
			// en la cabecera Authorization, así que no aplica.
			.csrf(AbstractHttpConfigurer::disable)
			.sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.formLogin(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.logout(AbstractHttpConfigurer::disable)
			.requestCache(AbstractHttpConfigurer::disable)
			.anonymous(AbstractHttpConfigurer::disable)
			.authorizeHttpRequests(MatrizDePermisos::aplicar)
			.oauth2ResourceServer(servidor -> servidor
				.jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorDeRoles()))
				.authenticationEntryPoint(RespuestasDeSeguridad.noAutenticado())
				.accessDeniedHandler(RespuestasDeSeguridad.sinPermiso()))
			.exceptionHandling(errores -> errores
				.authenticationEntryPoint(RespuestasDeSeguridad.noAutenticado())
				.accessDeniedHandler(RespuestasDeSeguridad.sinPermiso()));
		return http.build();
	}

	/** El claim {@code rol} ("USUARIO" o "ADMIN") pasa a ser la autoridad ROLE_USUARIO o ROLE_ADMIN. */
	private static JwtAuthenticationConverter convertidorDeRoles() {
		var roles = new JwtGrantedAuthoritiesConverter();
		roles.setAuthoritiesClaimName(ClaimsDelToken.ROL);
		roles.setAuthorityPrefix("ROLE_");
		var convertidor = new JwtAuthenticationConverter();
		convertidor.setJwtGrantedAuthoritiesConverter(roles);
		return convertidor;
	}

	/** Revisa la firma y que no esté vencido (con un minuto de margen por la diferencia de relojes). */
	@Bean
	JwtDecoder decodificadorDeTokens() {
		return NimbusJwtDecoder.withSecretKey(secreto).macAlgorithm(MacAlgorithm.HS256).build();
	}

	@Bean
	JwtEncoder codificadorDeTokens() {
		return new NimbusJwtEncoder(new ImmutableSecret<>(secreto));
	}

	/** BCrypt: cada contraseña con su propia sal; se compara con {@code matches}, nunca con {@code equals}. */
	@Bean
	PasswordEncoder codificadorDeContrasenas() {
		return new BCryptPasswordEncoder();
	}
}
