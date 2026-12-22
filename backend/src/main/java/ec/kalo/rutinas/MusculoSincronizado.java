package ec.kalo.rutinas;

import ec.kalo.rutinas.internal.dto.RutinasDtos;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Un músculo que trabaja un ejercicio: el código del catálogo ({@code GET /musculos}) y si es principal o
 * secundario. Viaja en la sincronización y sale en {@code GET /rutinas}. Es parte de la API del módulo.
 */
public record MusculoSincronizado(
		@NotBlank(message = RutinasDtos.FALTA_EL_MUSCULO)
		String musculo,

		@NotNull(message = RutinasDtos.ROL_INVALIDO)
		@Pattern(regexp = ReglasRutina.ROLES_MUSCULO, message = RutinasDtos.ROL_INVALIDO)
		String rol) {

	public static final String PRINCIPAL = "principal";

	public boolean esPrincipal() {
		return PRINCIPAL.equals(rol);
	}
}
