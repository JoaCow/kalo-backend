package ec.kalo.reconocimiento.internal.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.kalo.reconocimiento.internal.motor.FalloDelMotor;
import ec.kalo.reconocimiento.internal.service.ComidaNoReconocidaException;
import ec.kalo.reconocimiento.internal.service.ReconocimientoService;
import ec.kalo.reconocimiento.internal.service.ReglasReconocimiento;
import java.util.List;

import ec.kalo.compartido.DatosInvalidosException;
import ec.kalo.compartido.ServicioExternoNoDisponibleException;
import ec.kalo.reconocimiento.ReconocimientoDtos.AlimentoReconocido;
import ec.kalo.reconocimiento.ReconocimientoDtos.Punto;
import ec.kalo.reconocimiento.ReconocimientoDtos.Reconocimiento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/** Prueba la capa HTTP; el servicio es un doble de prueba. El 401 sin token está en {@code SeguridadTests}. */
@WebMvcTest(ReconocimientoController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReconocimientoControllerTests {

	private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0 };

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private ReconocimientoService servicio;

	@Test
	void devuelveLoReconocido() throws Exception {
		when(servicio.reconocer(any())).thenReturn(new Reconocimiento("Pescado", List.of(new AlimentoReconocido(
				"Pescado a la plancha", 180, 210, 38.0, 0.0, 5.5, new Punto(0.72, 0.45))), 210, 38.0, 0.0, 5.5, 8, "gemini"));

		mvc.perform((foto(JPEG)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.alimentos[0].punto.x").value(0.72))
			.andExpect(jsonPath("$.kcal").value(210))
			.andExpect(jsonPath("$.fuente").value("gemini"));
	}

	@Test
	void sinFotoOMuyGrandeResponde400() throws Exception {
		mvc.perform((multipart("/api/v1/reconocimiento")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Falta la foto (campo «foto»)."));
		mvc.perform((foto(new byte[ReglasReconocimiento.BYTES_MAXIMOS_FOTO + 1])))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("La foto debe pesar 2 MB o menos."));

		verify(servicio, never()).reconocer(any());
	}

	@Test
	void traduceLosErroresDelServicio() throws Exception {
		doThrow(new DatosInvalidosException("La foto debe ser un JPEG.")).when(servicio).reconocer(any());
		mvc.perform((foto("no es una foto".getBytes())))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("La foto debe ser un JPEG."));

		doThrow(new ComidaNoReconocidaException()).when(servicio).reconocer(any());
		mvc.perform((foto(JPEG)))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.detail").value("No se reconoció comida en la foto."));

		doThrow(new ServicioExternoNoDisponibleException(ReconocimientoService.NO_SE_PUDO,
				new FalloDelMotor("prueba"))).when(servicio).reconocer(any());
		mvc.perform((foto(JPEG)))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.detail").value("No se pudo reconocer la comida ahora. Intenta otra vez."));
	}

	private static MockMultipartHttpServletRequestBuilder foto(byte[] bytes) {
		return multipart("/api/v1/reconocimiento").file(new MockMultipartFile("foto", "plato.jpg", "image/jpeg", bytes));
	}
}
