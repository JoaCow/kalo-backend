package ec.kalo;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Falla si un módulo usa clases internas de otro o si hay dependencias circulares entre módulos. */
class ArquitecturaModularTests {

	private final ApplicationModules modulos = ApplicationModules.of(KaloBackendApplication.class);

	@Test
	void losModulosRespetanSusLimites() {
		modulos.verify();
	}
}
