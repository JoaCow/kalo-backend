package ec.kalo.rutinas;

import java.util.List;
import java.util.UUID;

import ec.kalo.rutinas.internal.dto.RutinasDtos;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import ec.kalo.compartido.ReglasDeSincronizacion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Un ejercicio dentro de una {@link RutinaSincronizada}. {@code musculos} es opcional al llegar: si es {@code null}
 * (una app anterior), no se tocan los músculos del ejercicio del catálogo; si viene, los reemplaza. Al salir siempre
 * viene. Es parte de la API del módulo.
 */
public record EjercicioSincronizado(
		@NotNull(message = ReglasDeSincronizacion.FALTA_ID)
		UUID id,

		@NotBlank(message = RutinasDtos.NOMBRE_EJERCICIO_VACIO)
		@Size(max = ReglasRutina.LONGITUD_MAXIMA_NOMBRE, message = RutinasDtos.NOMBRE_EJERCICIO_LARGO)
		String nombre,

		@NotNull(message = RutinasDtos.FALTAN_SERIES)
		@Min(value = 1, message = RutinasDtos.SERIES_FUERA_DE_RANGO)
		@Max(value = ReglasRutina.SERIES_MAXIMAS, message = RutinasDtos.SERIES_FUERA_DE_RANGO)
		Integer series,

		@NotNull(message = RutinasDtos.FALTAN_REPETICIONES)
		@Min(value = 1, message = RutinasDtos.REPETICIONES_FUERA_DE_RANGO)
		@Max(value = ReglasRutina.REPETICIONES_MAXIMAS, message = RutinasDtos.REPETICIONES_FUERA_DE_RANGO)
		Integer repeticiones,

		@Size(max = ReglasRutina.MUSCULOS_MAXIMOS, message = RutinasDtos.DEMASIADOS_MUSCULOS)
		List<@NotNull(message = RutinasDtos.MUSCULO_VACIO) @Valid MusculoSincronizado> musculos) {

	@AssertTrue(message = RutinasDtos.MUSCULOS_REPETIDOS)
	boolean isSinMusculosRepetidos() {
		return ReglasRutina.sinMusculosRepetidos(musculos);
	}

	@AssertTrue(message = RutinasDtos.DEMASIADOS_PRINCIPALES)
	boolean isComoMaximoTresPrincipales() {
		return ReglasRutina.principalesPermitidos(musculos);
	}
}
