package ec.kalo.alimentos.internal.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

import com.fasterxml.jackson.annotation.JsonProperty;

import ec.kalo.alimentos.internal.dto.Producto;
import ec.kalo.compartido.LimitesAlimento;
import ec.kalo.compartido.ServicioExternoNoDisponibleException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Implementación de {@link BuscadorDeProductos} con la API pública y gratuita de Open Food Facts. */
@Component
class OpenFoodFactsBuscador implements BuscadorDeProductos {

	private static final String URL_BASE = "https://world.openfoodfacts.org";
	private static final String RUTA_PRODUCTO = "/api/v2/product/{codigo}?fields={campos}";
	/**
	 * {@code quantity} no se usa, pero hace falta: si se piden {@code nutriments} sin {@code quantity}, Open Food
	 * Facts no devuelve {@code product_quantity} (comprobado el 2026-12-11).
	 */
	private static final String CAMPOS = "product_name,nutriments,quantity,product_quantity,product_quantity_unit";
	private static final double CANTIDAD_MINIMA = Double.parseDouble(LimitesAlimento.CANTIDAD_MINIMA_ENVASE);
	private static final double CANTIDAD_MAXIMA = Double.parseDouble(LimitesAlimento.CANTIDAD_MAXIMA_ENVASE);
	private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(5);
	/** Open Food Facts pide identificar la aplicación en el User-Agent. */
	private static final String AGENTE = "Kalo/0.1 (proyecto estudiantil)";

	private final RestClient cliente;

	OpenFoodFactsBuscador() {
		var fabrica = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(TIEMPO_MAXIMO).build());
		fabrica.setReadTimeout(TIEMPO_MAXIMO);
		this.cliente = RestClient.builder()
			.baseUrl(URL_BASE)
			.requestFactory(fabrica)
			.defaultHeader(HttpHeaders.USER_AGENT, AGENTE)
			.build();
	}

	@Override
	public Optional<Producto> buscarPorCodigoBarras(String codigoBarras) {
		try {
			RespuestaOff respuesta = cliente.get()
				.uri(RUTA_PRODUCTO, codigoBarras, CAMPOS)
				.retrieve()
				.body(RespuestaOff.class);
			return convertir(codigoBarras, respuesta);
		}
		catch (HttpClientErrorException.NotFound noExiste) {
			return Optional.empty();
		}
		catch (RestClientException error) {
			throw new ServicioExternoNoDisponibleException(
					"No se pudo consultar Open Food Facts. Intenta de nuevo en unos minutos.", error);
		}
	}

	/** Pasa la respuesta de Open Food Facts a un {@link Producto}; sin nombre o sin calorías válidas no sirve. */
	static Optional<Producto> convertir(String codigoBarras, RespuestaOff respuesta) {
		if (respuesta == null || respuesta.producto() == null) {
			return Optional.empty();
		}
		ProductoOff producto = respuesta.producto();
		Double kcal = producto.nutrientes() == null ? null : producto.nutrientes().kcalPor100Gramos();
		if (producto.nombre() == null || producto.nombre().isBlank() || !sonKcalValidas(kcal)) {
			return Optional.empty();
		}
		Nutrientes macros = macrosPosibles(producto.nutrientes());
		return Optional.of(new Producto(codigoBarras, recortar(producto.nombre().strip()), kcal, macros.proteinas(),
				macros.carbohidratos(), macros.grasas(), cantidadEnvase(producto)));
	}

	/**
	 * Un macro negativo pasa a {@code null} (desconocido); si los que quedan suman más de 100 g, no se puede saber
	 * cuál está mal y pasan todos a {@code null}. Un dato imposible no impide encontrar el producto.
	 */
	private static Nutrientes macrosPosibles(Nutrientes nutrientes) {
		Double proteinas = noNegativo(nutrientes.proteinas());
		Double carbohidratos = noNegativo(nutrientes.carbohidratos());
		Double grasas = noNegativo(nutrientes.grasas());
		if (!LimitesAlimento.sumaDeMacrosPosible(proteinas, carbohidratos, grasas)) {
			return new Nutrientes(nutrientes.kcalPor100Gramos(), null, null, null);
		}
		return new Nutrientes(nutrientes.kcalPor100Gramos(), proteinas, carbohidratos, grasas);
	}

	private static Double noNegativo(Double valor) {
		return valor != null && valor >= 0 ? valor : null;
	}

	private static boolean sonKcalValidas(Double kcal) {
		return kcal != null && kcal >= 0 && kcal <= LimitesAlimento.KCAL_MAXIMAS_POR_100_GRAMOS;
	}

	/**
	 * Solo se usa si viene en g o ml y en rango: otras unidades (kg, l, cl, oz) no se convierten, y un dato raro
	 * no debe impedir encontrar el producto.
	 */
	private static Double cantidadEnvase(ProductoOff producto) {
		String unidad = producto.unidad() == null ? "" : producto.unidad().strip().toLowerCase(Locale.ROOT);
		if (producto.cantidad() == null || !(unidad.equals("g") || unidad.equals("ml"))) {
			return null;
		}
		try {
			double cantidad = Double.parseDouble(producto.cantidad().strip());
			return cantidad >= CANTIDAD_MINIMA && cantidad <= CANTIDAD_MAXIMA ? cantidad : null;
		}
		catch (NumberFormatException noEsUnNumero) {
			return null;
		}
	}

	/** Recorta el nombre al máximo permitido, sin partir un emoji (en Java ocupa dos {@code char}). */
	private static String recortar(String nombre) {
		int maximo = LimitesAlimento.LONGITUD_MAXIMA_NOMBRE;
		if (nombre.length() <= maximo) {
			return nombre;
		}
		int fin = Character.isHighSurrogate(nombre.charAt(maximo - 1)) ? maximo - 1 : maximo;
		return nombre.substring(0, fin).strip();
	}

	record RespuestaOff(@JsonProperty("product") ProductoOff producto) {
	}

	/** {@code product_quantity} llega a veces como número y a veces como texto: como String, Jackson acepta los dos. */
	record ProductoOff(@JsonProperty("product_name") String nombre, @JsonProperty("nutriments") Nutrientes nutrientes,
			@JsonProperty("product_quantity") String cantidad, @JsonProperty("product_quantity_unit") String unidad) {

		ProductoOff(String nombre, Nutrientes nutrientes) {
			this(nombre, nutrientes, null, null);
		}
	}

	record Nutrientes(@JsonProperty("energy-kcal_100g") Double kcalPor100Gramos,
			@JsonProperty("proteins_100g") Double proteinas, @JsonProperty("carbohydrates_100g") Double carbohidratos,
			@JsonProperty("fat_100g") Double grasas) {

		Nutrientes(Double kcalPor100Gramos) {
			this(kcalPor100Gramos, null, null, null);
		}
	}
}
