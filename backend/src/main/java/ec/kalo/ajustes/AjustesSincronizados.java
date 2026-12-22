package ec.kalo.ajustes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

import ec.kalo.ajustes.internal.dto.ReglasAjustes;
import ec.kalo.compartido.ReglasDeSincronizacion;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Los ajustes de la app (hay uno solo, sin id), tal como viajan en la sincronización y en {@code /ajustes}. Llegan siempre completos: lo que
 * falta se guarda como {@code null} (no definido). Son datos de salud: no se escriben en el log. Es parte de la API del módulo.
 */
public record AjustesSincronizados(
		@NotNull(message = "Falta la meta de kcal diaria.")
		@Min(value = ReglasAjustes.META_MINIMA, message = ReglasAjustes.META_FUERA_DE_RANGO)
		@Max(value = ReglasAjustes.META_MAXIMA, message = ReglasAjustes.META_FUERA_DE_RANGO)
		Integer metaKcalDiaria,

		@Min(value = 0, message = ReglasAjustes.PROTEINAS_FUERA_DE_RANGO)
		@Max(value = ReglasAjustes.OBJETIVO_MAXIMO_GRAMOS, message = ReglasAjustes.PROTEINAS_FUERA_DE_RANGO)
		Integer objetivoProteinasGramos,

		@Min(value = 0, message = ReglasAjustes.CARBOHIDRATOS_FUERA_DE_RANGO)
		@Max(value = ReglasAjustes.OBJETIVO_MAXIMO_GRAMOS, message = ReglasAjustes.CARBOHIDRATOS_FUERA_DE_RANGO)
		Integer objetivoCarbohidratosGramos,

		@Min(value = 0, message = ReglasAjustes.GRASAS_FUERA_DE_RANGO)
		@Max(value = ReglasAjustes.OBJETIVO_MAXIMO_GRAMOS, message = ReglasAjustes.GRASAS_FUERA_DE_RANGO)
		Integer objetivoGrasasGramos,

		@Min(value = ReglasAjustes.ESTATURA_MINIMA_CM, message = ReglasAjustes.ESTATURA_FUERA_DE_RANGO)
		@Max(value = ReglasAjustes.ESTATURA_MAXIMA_CM, message = ReglasAjustes.ESTATURA_FUERA_DE_RANGO)
		Integer estaturaCm,

		LocalDate fechaNacimiento,

		@Pattern(regexp = ReglasAjustes.SEXOS, message = ReglasAjustes.SEXO_INVALIDO)
		String sexo,

		@Pattern(regexp = ReglasAjustes.NIVELES_ACTIVIDAD, message = ReglasAjustes.NIVEL_ACTIVIDAD_INVALIDO)
		String nivelActividad,

		@Pattern(regexp = ReglasAjustes.OBJETIVOS_PESO, message = ReglasAjustes.OBJETIVO_PESO_INVALIDO)
		String objetivoPeso,

		@NotNull(message = ReglasDeSincronizacion.FALTA_MODIFICADO_EN)
		LocalDateTime modificadoEn) {

	/** Sin fecha de nacimiento no hay nada que revisar. */
	@AssertTrue(message = ReglasAjustes.EDAD_FUERA_DE_RANGO)
	boolean isEdadPosible() {
		if (fechaNacimiento == null) {
			return true;
		}
		int edad = Period.between(fechaNacimiento, LocalDate.now()).getYears();
		return edad >= ReglasAjustes.EDAD_MINIMA && edad <= ReglasAjustes.EDAD_MAXIMA;
	}
}
