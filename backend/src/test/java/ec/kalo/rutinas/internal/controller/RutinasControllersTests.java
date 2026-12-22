package ec.kalo.rutinas.internal.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.kalo.rutinas.internal.service.ProgresoService;
import ec.kalo.rutinas.internal.service.RutinaService;
import java.util.List;

import ec.kalo.rutinas.internal.dto.RutinasDtos.EjercicioRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.ProgresoRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.RutinaRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.Sugerencia;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Prueba solo la capa HTTP (validación y JSON); los servicios son dobles de prueba. */
@WebMvcTest({ RutinaController.class, ProgresoController.class })
@AutoConfigureMockMvc(addFilters = false)
class RutinasControllersTests {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private RutinaService rutinas;

	@MockitoBean
	private ProgresoService progreso;

	@Test
	void creaUnaRutina() throws Exception {
		when(rutinas.crear(any())).thenReturn(
				new RutinaRespuesta(1L, "Piernas", List.of(new EjercicioRespuesta(2L, "Sentadilla", 3, 10, List.of()))));

		mvc.perform(post("/api/v1/rutinas").contentType(MediaType.APPLICATION_JSON).content("""
				{"nombre": "Piernas", "ejercicios": [{"nombre": "Sentadilla", "series": 3, "repeticiones": 10}]}
				"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.ejercicios[0].id").value(2))
			.andExpect(jsonPath("$.ejercicios[0].repeticiones").value(10));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			{"nombre": " ", "ejercicios": []}                                                             | Escribe el nombre de la rutina.
			{"nombre": "A"}                                                                               | Agrega al menos un ejercicio.
			{"nombre": "A", "ejercicios": [null]}                                                         | Hay un ejercicio vacío.
			{"nombre": "A", "ejercicios": [{"nombre": " ", "series": 3, "repeticiones": 10}]}             | Escribe el nombre del ejercicio.
			{"nombre": "A", "ejercicios": [{"nombre": "B", "series": 21, "repeticiones": 10}]}            | Las series deben estar entre 1 y 20.
			{"nombre": "A", "ejercicios": [{"nombre": "B", "series": 3}]}                                 | Faltan las repeticiones.
			{"nombre": "A", "ejercicios": [{"nombre": "B", "series": 3, "repeticiones": 10}, {"nombre": " b ", "series": 1, "repeticiones": 1}]} | La rutina tiene ejercicios con el mismo nombre.
			""")
	void rechazaUnaRutinaInvalida(String cuerpo, String mensaje) throws Exception {
		mvc.perform(post("/api/v1/rutinas").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail", containsString(mensaje)));

		verify(rutinas, never()).crear(any());
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			{"kilos": 501, "repeticiones": 10}                                        | Los kilos deben estar entre 0 y 500.
			{"kilos": -1, "repeticiones": 10}                                         | Los kilos deben estar entre 0 y 500.
			{"kilos": 60, "repeticiones": 101}                                        | Las repeticiones deben estar entre 1 y 100.
			{"kilos": 60, "repeticiones": 10, "realizadaEn": "2999-01-01T08:00:00"}   | La serie no puede estar en el futuro.
			""")
	void rechazaUnaSerieInvalida(String cuerpo, String mensaje) throws Exception {
		mvc.perform(post("/api/v1/ejercicios/1/series").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail", containsString(mensaje)));

		verify(progreso, never()).anotar(anyLong(), any());
	}

	@Test
	void sinHistorialLosKilosSugeridosVanComoNull() throws Exception {
		when(progreso.progresoDe(1)).thenReturn(
				new ProgresoRespuesta("Sentadilla", new Sugerencia(null, "Empieza."), List.of()));

		mvc.perform(get("/api/v1/ejercicios/1/progreso"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.sugerencia.*", hasItem((Object) null)))
			.andExpect(jsonPath("$.historial").isEmpty());
	}
}
