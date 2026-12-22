package ec.kalo.registro.internal.entity;

import ec.kalo.compartido.LimitesAlimento;

/**
 * Límites y cálculo de una comida. Los límites son texto porque las anotaciones de validación
 * ({@code @DecimalMax}) solo aceptan constantes de tipo String; deben coincidir con schema.sql.
 */
public final class ReglasComida {

	public static final int LONGITUD_MAXIMA_NOMBRE = LimitesAlimento.LONGITUD_MAXIMA_NOMBRE;
	public static final String KCAL_MAXIMAS_POR_100_GRAMOS = "" + LimitesAlimento.KCAL_MAXIMAS_POR_100_GRAMOS;
	public static final String GRAMOS_MAXIMOS = "5000";
	private static final double GRAMOS_DE_REFERENCIA = 100.0;

	private ReglasComida() {
	}

	/** Calorías de una porción: kcal por 100 g × gramos ÷ 100. */
	public static double calorias(double kcalPor100Gramos, double gramos) {
		return kcalPor100Gramos * gramos / GRAMOS_DE_REFERENCIA;
	}
}
