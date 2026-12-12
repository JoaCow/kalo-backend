package ec.kalo.rutinas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import ec.kalo.rutinas.RutinasDtos.DiaRespuesta;
import ec.kalo.rutinas.RutinasDtos.SerieRespuesta;
import org.junit.jupiter.api.Test;

/** Prueba cómo se arma el progreso; los repositorios son dobles de prueba. */
class ProgresoServiceTests {

	private static final long ID = 7;
	private static final LocalDate AYER = LocalDate.of(2026, 12, 10);
	private static final LocalDate HOY = LocalDate.of(2026, 12, 11);

	private final EjercicioRepository ejercicios = mock();
	private final SerieRealizadaRepository series = mock();
	private final ProgresoService servicio = new ProgresoService(ejercicios, series);

	@Test
	void agrupaPorDiaYSugiereSegunElUltimo() {
		var ejercicio = new Ejercicio(new Rutina("Piernas"), " Sentadilla  Búlgara ", 1, 10);
		when(ejercicios.findById(ID)).thenReturn(Optional.of(ejercicio));
		when(series.findByEjercicioAndBorradoFalseOrderByRealizadaEnAscIdAsc("sentadilla búlgara")).thenReturn(List.of(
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
