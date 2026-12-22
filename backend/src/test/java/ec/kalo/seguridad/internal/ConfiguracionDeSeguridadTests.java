package ec.kalo.seguridad.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** La regla de arranque: fuera de esta Mac no hay backend sin un secreto de tokens suficiente. */
class ConfiguracionDeSeguridadTests {

	private static final String SECRETO = "un-secreto-de-al-menos-32-bytes-para-firmar";

	@Test
	void enLaRedNoArrancaSinSecreto() {
		assertThatThrownBy(() -> new ConfiguracionDeSeguridad("", "192.0.2.1"))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("sin KALO_JWT_SECRETO");
	}

	@Test
	void unSecretoCortoNoSirveNiEnEstaMac() {
		assertThatThrownBy(() -> new ConfiguracionDeSeguridad("corto", "127.0.0.1"))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("demasiado corto")
			.hasMessageNotContaining("corto\"");
	}

	@Test
	void enEstaMacArrancaSinSecretoYEnLaRedConSecreto() {
		assertThatCode(() -> new ConfiguracionDeSeguridad("", "127.0.0.1")).doesNotThrowAnyException();
		assertThatCode(() -> new ConfiguracionDeSeguridad(SECRETO, "192.0.2.1")).doesNotThrowAnyException();
	}
}
