package ec.kalo.rutinas.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ec.kalo.rutinas.internal.entity.Ejercicio;
import ec.kalo.rutinas.internal.entity.EjercicioCatalogo;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import ec.kalo.rutinas.internal.entity.Rutina;
import ec.kalo.rutinas.internal.entity.SerieRealizada;
import ec.kalo.rutinas.internal.repository.EjercicioRepository;
import ec.kalo.rutinas.internal.repository.SerieRealizadaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import ec.kalo.rutinas.internal.dto.RutinasDtos.DiaRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.SerieRespuesta;
import ec.kalo.TokensDePrueba;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Prueba cómo se arma el progreso; los repositorios son dobles de prueba. */
class ProgresoServiceTests {

	private static final long ID = 7;
	private static final LocalDate AYER = LocalDate.of(2026, 12, 10);
	private static final LocalDate HOY = LocalDate.of(2026, 12, 11);

	private final EjercicioRepository ejercicios = mock();
	private final SerieRealizadaRepository series = mock();
	private final ProgresoService servicio = new ProgresoServiceImpl(ejercicios, series);

	@BeforeEach
	void comoElUsuarioPrincipal() {
		TokensDePrueba.comoUsuario(1);
	}

	@AfterEach
	void olvidarElUsuario() {
		TokensDePrueba.sinUsuario();
	}

	@Test
	void agrupaPorDiaYSugiereSegunElUltimo() {
		var ejercicio = new Ejercicio(new Rutina("Piernas"), new EjercicioCatalogo(" Sentadilla  Búlgara "), 1, 10);
		when(ejercicios.findByIdAndRutinaUsuarioId(ID, 1)).thenReturn(Optional.of(ejercicio));
		when(series.findByCatalogoAndBorradoFalseOrderByRealizadaEnAscIdAsc(ejercicio.getCatalogo())).thenReturn(List.of(
				new SerieRealizada(ejercicio, 80, 10, AYER.atTime(23, 59)),
				new SerieRealizada(ejercicio, 50, 12, HOY.atStartOfDay()),
				new SerieRealizada(ejercicio, 60, 10, HOY.atTime(9, 0))));

		var progreso = servicio.progresoDe(ID);

		assertThat(progreso.sugerencia().kilos()).isEqualTo(62.5);
		assertThat(progreso.historial()).extracting(DiaRespuesta::fecha).containsExactly(HOY, AYER);
		assertThat(progreso.historial()).extracting(DiaRespuesta::mejorKilos).containsExactly(60.0, 80.0);
		assertThat(progreso.historial().getFirst().series()).extracting(SerieRespuesta::kilos).containsExactly(50.0, 60.0);
	}

	@Test
	void elNombreSeComparaSinMayusculasNiEspaciosSobrantes() {
		assertThat(ReglasRutina.normalizar("  Press   de BANCA ")).isEqualTo("press de banca");
	}
}
