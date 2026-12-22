package ec.kalo.alimentos.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import ec.kalo.alimentos.internal.dto.Producto;
import java.util.Optional;

import ec.kalo.alimentos.internal.service.OpenFoodFactsBuscador.Nutrientes;
import ec.kalo.alimentos.internal.service.OpenFoodFactsBuscador.ProductoOff;
import ec.kalo.alimentos.internal.service.OpenFoodFactsBuscador.RespuestaOff;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

/** Prueba la conversión de la respuesta sin llamar a internet. */
class OpenFoodFactsBuscadorTests {

	private static final String CODIGO = "7861234567890";

	@Test
	void convierteUnProductoCompleto() {
		var respuesta = new RespuestaOff(new ProductoOff("  Galletas de avena ", new Nutrientes(450.0)));

		assertThat(OpenFoodFactsBuscador.convertir(CODIGO, respuesta))
			.contains(new Producto(CODIGO, "Galletas de avena", 450.0, null, null, null, null));
	}

	@Test
	void sinNombreOSinCaloriasNoDevuelveNada() {
		assertThat(OpenFoodFactsBuscador.convertir(CODIGO, null)).isEmpty();
		assertThat(OpenFoodFactsBuscador.convertir(CODIGO, new RespuestaOff(null))).isEmpty();
		assertThat(OpenFoodFactsBuscador.convertir(CODIGO,
				new RespuestaOff(new ProductoOff(" ", new Nutrientes(450.0))))).isEmpty();
		assertThat(OpenFoodFactsBuscador.convertir(CODIGO,
				new RespuestaOff(new ProductoOff("Agua", new Nutrientes(null))))).isEmpty();
		assertThat(OpenFoodFactsBuscador.convertir(CODIGO,
				new RespuestaOff(new ProductoOff("Agua", null)))).isEmpty();
	}

	@Test
	void unProductoSiempreSePuedeGuardar() {
		assertThat(convertir("a".repeat(150), 450.0)).hasValueSatisfying(p -> assertThat(p.nombre()).hasSize(100));
		assertThat(convertir("a".repeat(99) + "🍪", 450.0)).as("no parte el emoji")
			.hasValueSatisfying(p -> assertThat(p.nombre()).isEqualTo("a".repeat(99)));
		assertThat(convertir("Grasa pura", 900.0)).isPresent();
		assertThat(convertir("Imposible", 900.1)).isEmpty();
		assertThat(convertir("Negativo", -1.0)).isEmpty();
	}

	@Test
	void leeLosMacrosYDescartaLosImposibles() throws Exception {
		assertThat(macros("\"proteins_100g\": 12.5, \"carbohydrates_100g\": 60, \"fat_100g\": 8"))
			.containsExactly(12.5, 60.0, 8.0);
		assertThat(macros("\"proteins_100g\": -3, \"fat_100g\": 8")).as("solo el negativo queda en null")
			.containsExactly(null, null, 8.0);
		assertThat(macros("\"proteins_100g\": 50, \"carbohydrates_100g\": 50, \"fat_100g\": 0.1"))
			.as("si la suma pasa de 100, no se sabe cuál está mal").containsExactly(null, null, null);
		assertThat(macros("")).as("el producto se encuentra igual").containsExactly(null, null, null);
	}

	/** Convierte un JSON como el de Open Food Facts y devuelve proteínas, carbohidratos y grasas. */
	private static java.util.List<Double> macros(String nutrientes) throws Exception {
		String json = "{\"product\": {\"product_name\": \"Avena\", \"nutriments\": {\"energy-kcal_100g\": 389"
				+ (nutrientes.isEmpty() ? "" : ", " + nutrientes) + "}}}";
		Producto producto = OpenFoodFactsBuscador.convertir(CODIGO, JsonMapper.shared().readValue(json, RespuestaOff.class))
			.orElseThrow();
		return java.util.Arrays.asList(producto.proteinasPor100Gramos(), producto.carbohidratosPor100Gramos(),
				producto.grasasPor100Gramos());
	}

	private static Optional<Producto> convertir(String nombre, Double kcal) {
		return OpenFoodFactsBuscador.convertir(CODIGO, new RespuestaOff(new ProductoOff(nombre, new Nutrientes(kcal))));
	}

	@ParameterizedTest(name = "{0}, {1} → {2}")
	@CsvSource(nullValues = "null", textBlock = """
			330,     '"ml"',  330.0
			'"330"', '"ml"',  330.0
			'"51.5"','"g"',   51.5
			400,     '"G"',   400.0
			1,       '"kg"',  null
			33,      '"cl"',  null
			12,      '"oz"',  null
			330,     null,    null
			null,    '"ml"',  null
			'"lata"','"ml"',  null
			0,       '"g"',   null
			6000,    '"ml"',  null
			""")
	void leeLaCantidadDelEnvaseSoloEnGOMl(String cantidad, String unidad, Double esperado) {
		String json = """
				{"product": {"product_name": "Bebida", "nutriments": {"energy-kcal_100g": 42},
				 "product_quantity": %s, "product_quantity_unit": %s}}
				""".formatted(cantidad, unidad);

		RespuestaOff respuesta = JsonMapper.shared().readValue(json, RespuestaOff.class);

		assertThat(OpenFoodFactsBuscador.convertir(CODIGO, respuesta))
			.hasValueSatisfying(producto -> assertThat(producto.cantidadEnvase()).isEqualTo(esperado));
	}
}
