package ec.kalo.rutinas.internal.service;

import static org.assertj.core.api.Assertions.assertThat;

import ec.kalo.rutinas.internal.entity.Ejercicio;
import ec.kalo.rutinas.internal.entity.EjercicioCatalogo;
import ec.kalo.rutinas.internal.entity.Rutina;
import ec.kalo.rutinas.internal.entity.SerieRealizada;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import ec.kalo.rutinas.internal.dto.RutinasDtos.Sugerencia;
import org.junit.jupiter.api.Test;

class ReglasSugerenciaTests {

	/** Objetivo: 3 series de 10 repeticiones. */
	private static final Ejercicio SENTADILLA = new Ejercicio(new Rutina("Piernas"), new EjercicioCatalogo("Sentadilla"), 3, 10);

	@Test
	void sinHistorialNoSugierePeso() {
		Sugerencia sugerencia = ReglasSugerencia.sugerir(SENTADILLA, List.of());

		assertThat(sugerencia.kilos()).isNull();
		assertThat(sugerencia.mensaje()).contains("puedas controlar");
	}

	@Test
	void siCompletoElObjetivoSubeElPeso() {
		assertThat(sugerir(serie(60, 10), serie(60, 10), serie(60, 12)).kilos()).isEqualTo(62.5);
	}

	@Test
	void siNoLoCompletoRepiteElPeso() {
		assertThat(sugerir(serie(60, 10), serie(60, 10)).kilos()).as("faltó una serie").isEqualTo(60);
		assertThat(sugerir(serie(60, 10), serie(60, 10), serie(60, 9)).kilos()).as("faltó una repetición").isEqualTo(60);
	}

	@Test
	void unIntentoSueltoConMasPesoNoCuenta() {
		var dosPorDiez = new Ejercicio(new Rutina("Piernas"), new EjercicioCatalogo("Sentadilla"), 2, 10);
		var series = List.of(serie(60, 10), serie(60, 10), serie(100, 1));

		assertThat(ReglasSugerencia.sugerir(dosPorDiez, series).kilos()).isEqualTo(62.5);
	}

	@Test
	void siCompletoConVariosPesosCuentaElMayor() {
		var unaPorDiez = new Ejercicio(new Rutina("Piernas"), new EjercicioCatalogo("Sentadilla"), 1, 10);

		assertThat(ReglasSugerencia.sugerir(unaPorDiez, List.of(serie(60, 10), serie(40, 10))).kilos()).isEqualTo(62.5);
	}

	@Test
	void siNoCompletoConNingunPesoRepiteElMayor() {
		assertThat(sugerir(serie(40, 10), serie(40, 10), serie(60, 10)).kilos()).isEqualTo(60);
	}

	@Test
	void conElPesoDelCuerpoSugiereUnaRepeticionMas() {
		Sugerencia completo = sugerir(serie(0, 10), serie(0, 10), serie(0, 10));
		assertThat(completo.kilos()).isZero();
		assertThat(completo.mensaje()).contains("una repetición más");

		Sugerencia incompleto = sugerir(serie(0, 10));
		assertThat(incompleto.kilos()).isZero();
		assertThat(incompleto.mensaje()).doesNotContain("una repetición más");
	}

	@Test
	void nuncaPasaDe500Kilos() {
		assertThat(sugerir(serie(499, 10), serie(499, 10), serie(499, 10)).kilos()).isEqualTo(500);
		assertThat(sugerir(serie(500, 10), serie(500, 10), serie(500, 10)).kilos()).isEqualTo(500);
	}

	private static Sugerencia sugerir(SerieRealizada... series) {
		return ReglasSugerencia.sugerir(SENTADILLA, Stream.of(series).toList());
	}

	private static SerieRealizada serie(double kilos, int repeticiones) {
		return new SerieRealizada(SENTADILLA, kilos, repeticiones, LocalDateTime.of(2026, 12, 11, 8, 0));
	}
}
