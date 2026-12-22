package ec.kalo.alimentos.internal.dto;

import ec.kalo.compartido.LimitesAlimento;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Lo que entra por HTTP en el módulo de alimentos. */
public final class AlimentosDtos {

	/** EAN-8, UPC-A (12), EAN-13 y GTIN-14: solo dígitos, de 8 a 14. */
	public static final String PATRON_CODIGO_BARRAS = LimitesAlimento.PATRON_CODIGO_BARRAS;
	public static final String CODIGO_INVALIDO = LimitesAlimento.CODIGO_INVALIDO;
	/** Como texto porque {@code @DecimalMax} solo acepta constantes de tipo String. */
	public static final String KCAL_MAXIMAS = "" + LimitesAlimento.KCAL_MAXIMAS_POR_100_GRAMOS;
	/** Los usa también {@link ec.kalo.alimentos.ProductoSincronizado}, para que las dos entradas validen igual. */
	public static final String NOMBRE_VACIO = "Escribe el nombre del producto.";
	public static final String NOMBRE_LARGO = "El nombre puede tener como máximo " + LimitesAlimento.LONGITUD_MAXIMA_NOMBRE
			+ " caracteres.";
	public static final String FALTAN_KCAL = "Faltan las kcal por 100 g.";
	public static final String KCAL_NEGATIVAS = "Las kcal por 100 g no pueden ser negativas.";
	public static final String KCAL_DEMASIADAS = "Las kcal por 100 g pueden ser como máximo " + KCAL_MAXIMAS + ".";
	public static final String CANTIDAD_FUERA_DE_RANGO = "La cantidad del envase debe estar entre 0,1 y "
			+ LimitesAlimento.CANTIDAD_MAXIMA_ENVASE + " (g o ml).";
	public static final String PORCION_FUERA_DE_RANGO = "La porción debe estar entre 0,1 y "
			+ LimitesAlimento.CANTIDAD_MAXIMA_ENVASE + " (g o ml).";

	private AlimentosDtos() {
	}

	/** Datos para guardar un producto en el catálogo propio; el código de barras va en la ruta. */
	public record DatosProducto(
			@NotBlank(message = NOMBRE_VACIO)
			@Size(max = LimitesAlimento.LONGITUD_MAXIMA_NOMBRE, message = NOMBRE_LARGO)
			String nombre,

			@NotNull(message = FALTAN_KCAL)
			@DecimalMin(value = "0", message = KCAL_NEGATIVAS)
			@DecimalMax(value = KCAL_MAXIMAS, message = KCAL_DEMASIADAS)
			Double kcalPor100Gramos,

			/** Opcional: g o ml del envase entero. */
			@DecimalMin(value = LimitesAlimento.CANTIDAD_MINIMA_ENVASE, message = CANTIDAD_FUERA_DE_RANGO)
			@DecimalMax(value = LimitesAlimento.CANTIDAD_MAXIMA_ENVASE, message = CANTIDAD_FUERA_DE_RANGO)
			Double cantidadEnvase) {
	}
}
