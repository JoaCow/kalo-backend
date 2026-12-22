package ec.kalo.ajustes.internal.dto;

/** Límites y mensajes de los ajustes. Los límites deben coincidir con los CHECK de schema.sql. */
public final class ReglasAjustes {

	public static final int META_MINIMA = 500;
	public static final int META_MAXIMA = 10000;
	public static final String META_FUERA_DE_RANGO = "La meta de kcal diaria debe estar entre " + META_MINIMA + " y "
			+ META_MAXIMA + ".";

	public static final int OBJETIVO_MAXIMO_GRAMOS = 1000;
	public static final String PROTEINAS_FUERA_DE_RANGO = "El objetivo de proteínas debe estar entre 0 y "
			+ OBJETIVO_MAXIMO_GRAMOS + " g.";
	public static final String CARBOHIDRATOS_FUERA_DE_RANGO = "El objetivo de carbohidratos debe estar entre 0 y "
			+ OBJETIVO_MAXIMO_GRAMOS + " g.";
	public static final String GRASAS_FUERA_DE_RANGO = "El objetivo de grasas debe estar entre 0 y " + OBJETIVO_MAXIMO_GRAMOS
			+ " g.";

	public static final int ESTATURA_MINIMA_CM = 100;
	public static final int ESTATURA_MAXIMA_CM = 250;
	public static final String ESTATURA_FUERA_DE_RANGO = "La estatura debe estar entre " + ESTATURA_MINIMA_CM + " y "
			+ ESTATURA_MAXIMA_CM + " cm.";

	public static final int EDAD_MINIMA = 10;
	public static final int EDAD_MAXIMA = 100;
	public static final String EDAD_FUERA_DE_RANGO = "La fecha de nacimiento debe dar una edad entre " + EDAD_MINIMA + " y "
			+ EDAD_MAXIMA + " años.";

	/** Valores permitidos, tal cual (sin convertir mayúsculas ni sinónimos). */
	public static final String SEXOS = "masculino|femenino";
	public static final String SEXO_INVALIDO = "El sexo debe ser masculino o femenino.";
	public static final String NIVELES_ACTIVIDAD = "sedentario|ligero|moderado|alto|muyAlto";
	public static final String NIVEL_ACTIVIDAD_INVALIDO = "El nivel de actividad debe ser sedentario, ligero, moderado, alto "
			+ "o muyAlto.";
	public static final String OBJETIVOS_PESO = "bajar|mantener|subir";
	public static final String OBJETIVO_PESO_INVALIDO = "El objetivo de peso debe ser bajar, mantener o subir.";

	private ReglasAjustes() {
	}
}
