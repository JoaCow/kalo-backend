package ec.kalo.alimentos;

import java.time.LocalDateTime;

import ec.kalo.alimentos.internal.dto.AlimentosDtos;
import ec.kalo.compartido.LimitesAlimento;
import ec.kalo.compartido.ReglasDeSincronizacion;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Un producto del catálogo propio tal como viaja en la sincronización. Se identifica por su código de barras y no
 * se borra. Es parte de la API del módulo.
 */
public record ProductoSincronizado(
		@NotNull(message = "Falta el código de barras.")
		@Pattern(regexp = AlimentosDtos.PATRON_CODIGO_BARRAS, message = AlimentosDtos.CODIGO_INVALIDO)
		String codigoBarras,

		@NotBlank(message = AlimentosDtos.NOMBRE_VACIO)
		@Size(max = LimitesAlimento.LONGITUD_MAXIMA_NOMBRE, message = AlimentosDtos.NOMBRE_LARGO)
		String nombre,

		@NotNull(message = AlimentosDtos.FALTAN_KCAL)
		@DecimalMin(value = "0", message = AlimentosDtos.KCAL_NEGATIVAS)
		@DecimalMax(value = AlimentosDtos.KCAL_MAXIMAS, message = AlimentosDtos.KCAL_DEMASIADAS)
		Double kcalPor100Gramos,

		@DecimalMin(value = "0", message = LimitesAlimento.PROTEINAS_NEGATIVAS)
		Double proteinasPor100Gramos,

		@DecimalMin(value = "0", message = LimitesAlimento.CARBOHIDRATOS_NEGATIVOS)
		Double carbohidratosPor100Gramos,

		@DecimalMin(value = "0", message = LimitesAlimento.GRASAS_NEGATIVAS)
		Double grasasPor100Gramos,

		@DecimalMin(value = LimitesAlimento.CANTIDAD_MINIMA_ENVASE, message = AlimentosDtos.CANTIDAD_FUERA_DE_RANGO)
		@DecimalMax(value = LimitesAlimento.CANTIDAD_MAXIMA_ENVASE, message = AlimentosDtos.CANTIDAD_FUERA_DE_RANGO)
		Double cantidadEnvase,

		/** El tamaño de una porción según la etiqueta, en g o ml; {@code null} si no se conoce. */
		@DecimalMin(value = LimitesAlimento.CANTIDAD_MINIMA_ENVASE, message = AlimentosDtos.PORCION_FUERA_DE_RANGO)
		@DecimalMax(value = LimitesAlimento.CANTIDAD_MAXIMA_ENVASE, message = AlimentosDtos.PORCION_FUERA_DE_RANGO)
		Double porcionGramos,

		@NotNull(message = ReglasDeSincronizacion.FALTA_MODIFICADO_EN)
		LocalDateTime modificadoEn) {

	/** Los macros que faltan ({@code null}) son desconocidos y no cuentan en la suma. */
	@AssertTrue(message = LimitesAlimento.MACROS_DEMASIADOS)
	boolean isSumaDeMacrosPosible() {
		return LimitesAlimento.sumaDeMacrosPosible(proteinasPor100Gramos, carbohidratosPor100Gramos, grasasPor100Gramos);
	}
}
