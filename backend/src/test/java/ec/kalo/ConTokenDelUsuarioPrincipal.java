package ec.kalo;

import java.time.Duration;
import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Para los tests de la API con base de datos: cada petición de MockMvc lleva, salvo que diga otra cosa, el token del
 * usuario 1 ("principal"), así esos tests siguen probando lo mismo que antes del login. Va con la propiedad
 * {@code KALO_JWT_SECRETO=}{@link TokensDePrueba#SECRETO}.
 */
@TestConfiguration
public class ConTokenDelUsuarioPrincipal {

	@Bean
	MockMvcBuilderCustomizer tokenDelUsuarioPrincipal(JwtEncoder codificador) {
		Instant ahora = Instant.now();
		String token = TokensDePrueba.token(codificador, 1, "principal", "ADMIN", ahora, ahora.plus(Duration.ofHours(1)));
		return constructor -> constructor
			.defaultRequest(MockMvcRequestBuilders.get("/").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
	}
}
