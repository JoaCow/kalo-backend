package ec.kalo.smartfit.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** El algoritmo del dígito verificador de la cédula ecuatoriana. */
class CedulaTests {

	@ParameterizedTest(name = "{0} es válida")
	@ValueSource(strings = { "1710034065", "0926687856", "0102030400", "2400000002", "3000000004" })
	void cedulasValidas(String cedula) {
		assertThat(Cedula.esValida(cedula)).isTrue();
	}

	@ParameterizedTest(name = "{0} no es válida")
	@ValueSource(strings = { "1710034064", "2500000001", "0060000001", "1760000000", "171003406", "17100340651",
			"17100340a5", "", "0000000000" })
	void cedulasInvalidas(String cedula) {
		assertThat(Cedula.esValida(cedula)).isFalse();
	}
}
