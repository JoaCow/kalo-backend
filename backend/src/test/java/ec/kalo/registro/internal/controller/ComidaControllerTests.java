package ec.kalo.registro.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.kalo.registro.internal.service.ComidaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Prueba solo la capa HTTP (validación y errores); el servicio es un doble de prueba. */
@WebMvcTest(ComidaController.class)
@AutoConfigureMockMvc(addFilters = false)
@ExtendWith(OutputCaptureExtension.class)
class ComidaControllerTests {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private ComidaService servicio;

	@Test
	void rechazaUnaComidaConDatosInvalidos() throws Exception {
		String cuerpo = """
				{"nombre": " ", "kcalPor100Gramos": 950, "gramos": 0}
				""";

		mvc.perform(post("/api/v1/comidas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail", containsString("Escribe el nombre de la comida.")))
			.andExpect(jsonPath("$.detail", containsString("Los gramos deben ser mayores que 0.")))
			.andExpect(jsonPath("$.detail", containsString("como máximo 900")));

		verify(servicio, never()).registrar(any());
	}

	@Test
	void rechazaUnJsonMalFormado() throws Exception {
		mvc.perform(post("/api/v1/comidas").contentType(MediaType.APPLICATION_JSON).content("{\"gramos\": \"mucho\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail", containsString("no es un JSON válido")));
	}

	@Test
	void rechazaUnaFechaConFormatoIncorrecto() throws Exception {
		mvc.perform(get("/api/v1/comidas").param("fecha", "ayer"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("El parámetro «fecha» no tiene un formato válido."));
	}

	@Test
	void losErroresDeSpringLlevanDetalleEnEspanol() throws Exception {
		mvc.perform(get("/api/v1/no-existe"))
			.andExpect(status().isNotFound())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.detail").value("La ruta solicitada no existe."));
		mvc.perform(put("/api/v1/comidas"))
			.andExpect(status().isMethodNotAllowed())
			.andExpect(header().exists("Allow"))
			.andExpect(jsonPath("$.detail").value("Esta ruta no admite ese método HTTP."));
		mvc.perform(post("/api/v1/comidas").contentType(MediaType.TEXT_PLAIN).content("hola"))
			.andExpect(status().isUnsupportedMediaType())
			.andExpect(jsonPath("$.detail").value("Los datos deben enviarse en formato JSON."));
	}

	@Test
	void unErrorInesperadoQuedaEnElLogPeroNoEnLaRespuesta(CapturedOutput salida) throws Exception {
		when(servicio.resumenDe(any())).thenThrow(new IllegalStateException("detalle interno"));

		mvc.perform(get("/api/v1/comidas"))
			.andExpect(status().isInternalServerError())
			.andExpect(jsonPath("$.detail", containsString("error inesperado")))
			.andExpect(content().string(not(containsString("detalle interno"))));

		assertThat(salida).contains("IllegalStateException: detalle interno");
	}
}
