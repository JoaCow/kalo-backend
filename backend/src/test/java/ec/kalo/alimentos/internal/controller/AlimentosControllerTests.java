package ec.kalo.alimentos.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.kalo.alimentos.internal.dto.Producto;
import ec.kalo.alimentos.internal.service.CatalogoService;
import java.util.Optional;

import ec.kalo.alimentos.internal.dto.AlimentosDtos.DatosProducto;
import ec.kalo.compartido.ServicioExternoNoDisponibleException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Prueba la capa HTTP sin llamar a Open Food Facts: el catálogo es un doble de prueba. */
@WebMvcTest(AlimentosController.class)
@AutoConfigureMockMvc(addFilters = false)
@ExtendWith(OutputCaptureExtension.class)
class AlimentosControllerTests {

	private static final String CODIGO = "7861234567890";

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private CatalogoService catalogo;

	@Test
	void devuelveElProductoEncontrado() throws Exception {
		when(catalogo.buscarPorCodigoBarras(CODIGO))
			.thenReturn(Optional.of(new Producto(CODIGO, "Galletas de avena", 450.0, null, null, null, null)));

		mvc.perform(get("/api/v1/alimentos/{codigo}", CODIGO))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.nombre").value("Galletas de avena"))
			.andExpect(jsonPath("$.kcalPor100Gramos").value(450.0))
			.andExpect(jsonPath("$.cantidadEnvase").isEmpty());
	}

	@Test
	void respondeNoEncontradoSiNoHayProducto() throws Exception {
		when(catalogo.buscarPorCodigoBarras(CODIGO)).thenReturn(Optional.empty());

		mvc.perform(get("/api/v1/alimentos/{codigo}", CODIGO))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail")
				.value("No se encontró el producto " + CODIGO + " o no tiene calorías registradas."));
	}

	@Test
	void rechazaUnCodigoQueNoEsDeBarras() throws Exception {
		mvc.perform(get("/api/v1/alimentos/{codigo}", "abc123"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("El código de barras debe tener entre 8 y 14 dígitos."));

		verify(catalogo, never()).buscarPorCodigoBarras(anyString());
	}

	@Test
	void siFallaOpenFoodFactsLaCausaQuedaEnElLog(CapturedOutput salida) throws Exception {
		when(catalogo.buscarPorCodigoBarras(CODIGO)).thenThrow(
				new ServicioExternoNoDisponibleException("Intenta de nuevo.", new IllegalStateException("la causa real")));

		mvc.perform(get("/api/v1/alimentos/{codigo}", CODIGO))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.detail").value("Intenta de nuevo."));

		assertThat(salida).contains("la causa real");
	}

	@Test
	void guardaUnProducto() throws Exception {
		when(catalogo.guardar(CODIGO, new DatosProducto("Agua mineral", 0.0, 500.0)))
			.thenReturn(new Producto(CODIGO, "Agua mineral", 0.0, null, null, null, 500.0));

		mvc.perform(put("/api/v1/alimentos/{codigo}", CODIGO).contentType(MediaType.APPLICATION_JSON).content("""
				{"nombre": "Agua mineral", "kcalPor100Gramos": 0, "cantidadEnvase": 500}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.codigoBarras").value(CODIGO))
			.andExpect(jsonPath("$.nombre").value("Agua mineral"))
			.andExpect(jsonPath("$.kcalPor100Gramos").value(0.0))
			.andExpect(jsonPath("$.cantidadEnvase").value(500.0));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			abc123        | {"nombre": "Agua", "kcalPor100Gramos": 0}   | El código de barras debe tener entre 8 y 14 dígitos.
			7862127130502 | {"nombre": " ", "kcalPor100Gramos": 0}      | Escribe el nombre del producto.
			7862127130502 | {"nombre": "Agua"}                          | Faltan las kcal por 100 g.
			7862127130502 | {"nombre": "Agua", "kcalPor100Gramos": -1}  | Las kcal por 100 g no pueden ser negativas.
			7862127130502 | {"nombre": "Agua", "kcalPor100Gramos": 901} | Las kcal por 100 g pueden ser como máximo 900.
			7862127130502 | {"nombre": "Agua", "kcalPor100Gramos": 0, "cantidadEnvase": 0.05} | La cantidad del envase debe estar entre 0,1 y 5000 (g o ml).
			7862127130502 | {"nombre": "Agua", "kcalPor100Gramos": 0, "cantidadEnvase": 5001} | La cantidad del envase debe estar entre 0,1 y 5000 (g o ml).
			""")
	void rechazaUnProductoInvalido(String codigo, String cuerpo, String mensaje) throws Exception {
		mvc.perform(put("/api/v1/alimentos/{codigo}", codigo).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail", containsString(mensaje)));

		verify(catalogo, never()).guardar(anyString(), any());
	}

	@Test
	void rechazaUnNombreDemasiadoLargo() throws Exception {
		String cuerpo = "{\"nombre\": \"" + "a".repeat(101) + "\", \"kcalPor100Gramos\": 0}";

		mvc.perform(put("/api/v1/alimentos/{codigo}", CODIGO).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("El nombre puede tener como máximo 100 caracteres."));
	}

	@Test
	void guardaUnProductoSinCantidadDelEnvase() throws Exception {
		when(catalogo.guardar(CODIGO, new DatosProducto("Agua", 0.0, null))).thenReturn(new Producto(CODIGO, "Agua", 0.0, null, null, null, null));

		mvc.perform(put("/api/v1/alimentos/{codigo}", CODIGO).contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\": \"Agua\", \"kcalPor100Gramos\": 0}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.cantidadEnvase").isEmpty());
	}
}
