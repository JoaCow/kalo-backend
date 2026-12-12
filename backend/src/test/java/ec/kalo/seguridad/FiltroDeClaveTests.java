package ec.kalo.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class FiltroDeClaveTests {

	/** Clave falsa, solo para los tests. */
	private static final String CLAVE = "clave-falsa-solo-para-los-tests-0123456789";
	private static final String SOLO_ESTA_MAC = "127.0.0.1";
	private static final String RED_DE_CASA = "192.168.1.20";

	private final FiltroDeClave filtro = new FiltroDeClave(CLAVE, RED_DE_CASA);

	@Test
	void sinCabeceraResponde401SinDecirSiLaRutaExiste() throws Exception {
		var respuesta = new MockHttpServletResponse();
		var cadena = new MockFilterChain();

		filtro.doFilter(new MockHttpServletRequest("GET", "/api/v1/no-existe"), respuesta, cadena);

		assertThat(respuesta.getStatus()).isEqualTo(401);
		assertThat(respuesta.getContentType()).startsWith("application/problem+json");
		assertThat(respuesta.getHeader(HttpHeaders.WWW_AUTHENTICATE)).isEqualTo("Bearer");
		assertThat(respuesta.getContentAsString()).contains("\"detail\":\"Falta la clave del servidor o no es correcta.\"");
		assertThat(cadena.getRequest()).as("no llegó a la API").isNull();
	}

	@Test
	void conUnaClaveEquivocadaResponde401() throws Exception {
		for (String cabecera : new String[] { "Bearer otra-clave", "Bearer " + CLAVE + "x", CLAVE, "Basic " + CLAVE }) {
			var respuesta = new MockHttpServletResponse();
			var cadena = new MockFilterChain();

			filtro.doFilter(peticionCon(cabecera), respuesta, cadena);

			assertThat(respuesta.getStatus()).as(cabecera).isEqualTo(401);
			assertThat(respuesta.getContentAsString()).as("no repite la clave").doesNotContain(CLAVE);
			assertThat(cadena.getRequest()).isNull();
		}
	}

	@Test
	void conLaClaveCorrectaDejaPasar() throws Exception {
		var cadena = new MockFilterChain();

		filtro.doFilter(peticionCon("Bearer " + CLAVE), new MockHttpServletResponse(), cadena);

		assertThat(cadena.getRequest()).isNotNull();
	}

	@Test
	void noArrancaSinClaveFueraDeEstaMac() {
		for (String direccion : new String[] { RED_DE_CASA, "0.0.0.0", "" }) {
			assertThatIllegalStateException().as(direccion)
				.isThrownBy(() -> new FiltroDeClave("", direccion))
				.withMessageContaining("sin clave");
		}
	}

	@Test
	void noArrancaConUnaClaveCorta() {
		String corta = "a".repeat(FiltroDeClave.LONGITUD_MINIMA - 1);

		assertThatIllegalStateException().isThrownBy(() -> new FiltroDeClave(corta, RED_DE_CASA))
			.withMessageContaining("al menos 32")
			.withMessageNotContaining(corta);
	}

	@Test
	void sinClaveEnEstaMacFuncionaComoAntes() throws Exception {
		var cadena = new MockFilterChain();

		new FiltroDeClave("", SOLO_ESTA_MAC).doFilter(new MockHttpServletRequest("GET", "/api/v1/pesos"),
				new MockHttpServletResponse(), cadena);

		assertThat(cadena.getRequest()).isNotNull();
	}

	private static MockHttpServletRequest peticionCon(String cabecera) {
		var peticion = new MockHttpServletRequest("GET", "/api/v1/pesos");
		peticion.addHeader(HttpHeaders.AUTHORIZATION, cabecera);
		return peticion;
	}
}
