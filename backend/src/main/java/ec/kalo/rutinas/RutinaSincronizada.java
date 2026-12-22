package ec.kalo.rutinas;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import ec.kalo.rutinas.internal.dto.RutinasDtos;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import ec.kalo.compartido.ReglasDeSincronizacion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Una rutina tal como viaja en la sincronización con el iPhone: completa, con sus ejercicios, que reemplazan a
 * los anteriores. Es parte de la API del módulo.
 */
public record RutinaSincronizada(
		@NotNull(message = ReglasDeSincronizacion.FALTA_ID)
		UUID id,

		@NotBlank(message = RutinasDtos.NOMBRE_RUTINA_VACIO)
		@Size(max = ReglasRutina.LONGITUD_MAXIMA_NOMBRE, message = RutinasDtos.NOMBRE_RUTINA_LARGO)
		String nombre,

		@NotEmpty(message = RutinasDtos.SIN_EJERCICIOS)
		@Size(max = ReglasRutina.EJERCICIOS_MAXIMOS, message = RutinasDtos.DEMASIADOS_EJERCICIOS)
		List<@NotNull(message = RutinasDtos.EJERCICIO_VACIO) @Valid EjercicioSincronizado> ejercicios,

		@NotNull(message = ReglasDeSincronizacion.FALTA_MODIFICADO_EN)
		LocalDateTime modificadoEn,

		boolean borrado) {

	@AssertTrue(message = RutinasDtos.NOMBRES_REPETIDOS)
	boolean isSinNombresRepetidos() {
		return ejercicios == null || ReglasRutina.sinNombresRepetidos(
				ejercicios.stream().filter(Objects::nonNull).map(EjercicioSincronizado::nombre));
	}
}
