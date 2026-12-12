package ec.kalo.registro;

import java.time.LocalDateTime;
import java.util.UUID;

import ec.kalo.compartido.LimitesAlimento;
import ec.kalo.compartido.Sincronizable;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/** Una comida tal como viaja en la sincronización con el iPhone. Es parte de la API pública del módulo. */
public record ComidaSincronizada(
		@NotNull(message = Sincronizable.FALTA_ID)
		UUID id,

		@NotBlank(message = ComidaDtos.NOMBRE_VACIO)
		@Size(max = ReglasComida.LONGITUD_MAXIMA_NOMBRE, message = ComidaDtos.NOMBRE_LARGO)
		String nombre,

		@NotNull(message = ComidaDtos.FALTAN_KCAL)
		@DecimalMin(value = "0", message = ComidaDtos.KCAL_NEGATIVAS)
		@DecimalMax(value = ReglasComida.KCAL_MAXIMAS_POR_100_GRAMOS, message = ComidaDtos.KCAL_MAXIMAS)
		Double kcalPor100Gramos,

		@DecimalMin(value = "0", message = LimitesAlimento.PROTEINAS_NEGATIVAS)
		Double proteinasPor100Gramos,

		@DecimalMin(value = "0", message = LimitesAlimento.CARBOHIDRATOS_NEGATIVOS)
		Double carbohidratosPor100Gramos,

		@DecimalMin(value = "0", message = LimitesAlimento.GRASAS_NEGATIVAS)
		Double grasasPor100Gramos,

		@NotNull(message = ComidaDtos.FALTAN_GRAMOS)
		@DecimalMin(value = "0", inclusive = false, message = ComidaDtos.GRAMOS_MINIMOS)
		@DecimalMax(value = ReglasComida.GRAMOS_MAXIMOS, message = ComidaDtos.GRAMOS_MAXIMOS)
		Double gramos,

		@NotNull(message = "Falta la hora de la comida.")
		@PastOrPresent(message = ComidaDtos.EN_EL_FUTURO)
		LocalDateTime consumidaEn,

		@NotNull(message = Sincronizable.FALTA_MODIFICADO_EN)
		LocalDateTime modificadoEn,

		boolean borrado) {

	/** Los macros que faltan ({@code null}) son desconocidos y no cuentan en la suma. */
	@AssertTrue(message = LimitesAlimento.MACROS_DEMASIADOS)
	boolean isSumaDeMacrosPosible() {
		return LimitesAlimento.sumaDeMacrosPosible(proteinasPor100Gramos, carbohidratosPor100Gramos, grasasPor100Gramos);
	}
}
