package ec.kalo.ajustes;

/** Límites y mensajes de los ajustes. Los límites deben coincidir con los CHECK de schema.sql. */
final class ReglasAjustes {

	static final int META_MINIMA = 500;
	static final int META_MAXIMA = 10000;
	static final String META_FUERA_DE_RANGO = "La meta de kcal diaria debe estar entre " + META_MINIMA + " y "
			+ META_MAXIMA + ".";

	static final int OBJETIVO_MAXIMO_GRAMOS = 1000;
	static final String PROTEINAS_FUERA_DE_RANGO = "El objetivo de proteínas debe estar entre 0 y "
			+ OBJETIVO_MAXIMO_GRAMOS + " g.";
	static final String CARBOHIDRATOS_FUERA_DE_RANGO = "El objetivo de carbohidratos debe estar entre 0 y "
			+ OBJETIVO_MAXIMO_GRAMOS + " g.";
	static final String GRASAS_FUERA_DE_RANGO = "El objetivo de grasas debe estar entre 0 y " + OBJETIVO_MAXIMO_GRAMOS
			+ " g.";

	static final int ESTATURA_MINIMA_CM = 100;
	static final int ESTATURA_MAXIMA_CM = 250;
	static final String ESTATURA_FUERA_DE_RANGO = "La estatura debe estar entre " + ESTATURA_MINIMA_CM + " y "
			+ ESTATURA_MAXIMA_CM + " cm.";

	static final int EDAD_MINIMA = 10;
	static final int EDAD_MAXIMA = 100;
	static final String EDAD_FUERA_DE_RANGO = "La fecha de nacimiento debe dar una edad entre " + EDAD_MINIMA + " y "
			+ EDAD_MAXIMA + " años.";

	/** Valores permitidos, tal cual (sin convertir mayúsculas ni sinónimos). */
	static final String SEXOS = "masculino|femenino";
	static final String SEXO_INVALIDO = "El sexo debe ser masculino o femenino.";
	static final String NIVELES_ACTIVIDAD = "sedentario|ligero|moderado|alto|muyAlto";
	static final String NIVEL_ACTIVIDAD_INVALIDO = "El nivel de actividad debe ser sedentario, ligero, moderado, alto "
			+ "o muyAlto.";
	static final String OBJETIVOS_PESO = "bajar|mantener|subir";
	static final String OBJETIVO_PESO_INVALIDO = "El objetivo de peso debe ser bajar, mantener o subir.";

	private ReglasAjustes() {
	}
}
