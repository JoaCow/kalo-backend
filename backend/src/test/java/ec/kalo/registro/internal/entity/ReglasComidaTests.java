package ec.kalo.registro.internal.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class ReglasComidaTests {

	@Test
	void caloriasSeCalculanPorGramos() {
		assertThat(ReglasComida.calorias(130, 150)).isEqualTo(195.0);
		assertThat(ReglasComida.calorias(130, 150.5)).isCloseTo(195.65, within(1e-9));
		assertThat(ReglasComida.calorias(0, 250)).isZero();
	}
}
