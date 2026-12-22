package ec.kalo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Las reglas del monolito modular, comprobadas con Spring Modulith: cada módulo solo usa la puerta (el paquete base)
 * de los módulos que declara en su {@code package-info.java}, sin ciclos, y su código interno queda en
 * {@code internal}.
 */
class ArquitecturaModularTests {

	/** De qué módulos depende cada uno. Debe coincidir con el README ("módulo → su API → de qué depende"). */
	private static final Map<String, Set<String>> DEPENDENCIAS = Map.ofEntries(
			Map.entry("compartido", Set.of()),
			Map.entry("seguridad", Set.of("compartido")),
			Map.entry("usuarios", Set.of("compartido")),
			Map.entry("alimentos", Set.of("compartido")),
			Map.entry("registro", Set.of("compartido", "alimentos")),
			Map.entry("peso", Set.of("compartido")),
			Map.entry("rutinas", Set.of("compartido")),
			Map.entry("ajustes", Set.of("compartido")),
			Map.entry("reconocimiento", Set.of("compartido")),
			Map.entry("smartfit", Set.of("compartido")),
			Map.entry("sincronizacion", Set.of("compartido", "alimentos", "registro", "peso", "rutinas", "ajustes")));

	/** La puerta de cada módulo. {@code compartido} son tipos comunes y {@code seguridad} no ofrece nada. */
	private static final Map<String, String> PUERTAS = Map.of(
			"alimentos", "AlimentosApi",
			"registro", "RegistroApi",
			"peso", "PesoApi",
			"rutinas", "RutinasApi",
			"ajustes", "AjustesApi",
			"reconocimiento", "ReconocimientoApi",
			"smartfit", "SmartfitApi",
			"sincronizacion", "SincronizacionApi",
			"usuarios", "UsuariosApi");

	private final ApplicationModules modulos = ApplicationModules.of(KaloBackendApplication.class);

	/** Falla si un módulo usa algo interno de otro, depende de uno no permitido o hay ciclos. */
	@Test
	void losModulosRespetanSusLimites() {
		modulos.verify();
	}

	@Test
	void cadaModuloDependeSoloDeLoDeclarado() {
		Map<String, Set<String>> reales = new TreeMap<>();
		for (ApplicationModule modulo : modulos) {
			reales.put(nombre(modulo), modulo.getDirectDependencies(modulos)
				.uniqueModules()
				.map(ArquitecturaModularTests::nombre)
				.collect(Collectors.toCollection(java.util.TreeSet::new)));
		}
		reales.forEach((modulo, usa) -> System.out.printf("%-15s → %s%n", modulo, usa.isEmpty() ? "(nada)" : usa));

		assertThat(reales).isEqualTo(new TreeMap<>(DEPENDENCIAS));
	}

	/** Lo único público para otros módulos es el paquete base: la puerta y sus records. Nada más vive ahí. */
	@Test
	void cadaModuloTieneUnaSolaPuerta() {
		for (ApplicationModule modulo : modulos) {
			Set<String> interfacesDelPaqueteBase = modulo.getBasePackage()
				.stream()
				.filter(clase -> clase.getPackageName().equals(modulo.getBasePackage().getName()))
				.filter(clase -> clase.isInterface() && !clase.getSimpleName().equals("package-info"))
				.map(clase -> clase.getSimpleName())
				.collect(Collectors.toSet());
			String puerta = PUERTAS.get(nombre(modulo));

			assertThat(interfacesDelPaqueteBase).as(nombre(modulo))
				.isEqualTo(puerta == null ? Set.of() : Set.of(puerta));
		}
	}

	private static String nombre(ApplicationModule modulo) {
		return modulo.getIdentifier().toString();
	}
}
