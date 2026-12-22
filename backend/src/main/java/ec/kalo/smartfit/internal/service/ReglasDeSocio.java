package ec.kalo.smartfit.internal.service;

/** Límites de un socio. Deben coincidir con los CHECK de schema.sql. */
final class ReglasDeSocio {

	static final int NOMBRE_MINIMO = 3;
	static final int NOMBRE_MAXIMO = 100;
	static final int CORREO_MAXIMO = 120;
	static final String PATRON_CORREO = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";
	static final int EDAD_MINIMA = 14;
	static final int EDAD_MAXIMA = 100;
	static final int ESTATURA_MINIMA_CM = 100;
	static final int ESTATURA_MAXIMA_CM = 250;
	static final int PESO_MINIMO_KG = 20;
	static final int PESO_MAXIMO_KG = 400;
	static final int DECIMALES_DEL_PESO = 2;
	static final String SEXOS = "masculino|femenino";
	static final String PLANES = "smart|black";
	/** Lo que cabe en carga_errores.motivo. */
	static final int MOTIVO_MAXIMO = 200;

	private ReglasDeSocio() {
	}
}
