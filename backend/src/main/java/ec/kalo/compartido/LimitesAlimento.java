package ec.kalo.compartido;

import java.util.Objects;
import java.util.stream.Stream;

/** Límites de cualquier alimento, se busque por código de barras o se escriba a mano; deben coincidir con schema.sql. */
public final class LimitesAlimento {

	public static final int LONGITUD_MAXIMA_NOMBRE = 100;
	/** La grasa pura tiene unas 900 kcal por 100 g; ningún alimento pasa de eso. */
	public static final int KCAL_MAXIMAS_POR_100_GRAMOS = 900;
	/** Contenido de un envase, en g o ml. Como texto porque {@code @DecimalMin} solo acepta constantes String. */
	public static final String CANTIDAD_MINIMA_ENVASE = "0.1";
	public static final String CANTIDAD_MAXIMA_ENVASE = "5000";

	/** Códigos EAN-8 a EAN-14. Lo usan el catálogo propio y las comidas que vienen de un producto. */
	public static final String PATRON_CODIGO_BARRAS = "\\d{8,14}";
	public static final String CODIGO_INVALIDO = "El código de barras debe tener entre 8 y 14 dígitos.";

	/** Proteínas, carbohidratos y grasas se miden en g por 100 g: juntos no pueden pasar de 100. */
	public static final double MACROS_MAXIMOS_POR_100_GRAMOS = 100;
	public static final String PROTEINAS_NEGATIVAS = "Las proteínas por 100 g no pueden ser negativas.";
	public static final String CARBOHIDRATOS_NEGATIVOS = "Los carbohidratos por 100 g no pueden ser negativos.";
	public static final String GRASAS_NEGATIVAS = "Las grasas por 100 g no pueden ser negativas.";
	public static final String MACROS_DEMASIADOS = "Las proteínas, los carbohidratos y las grasas juntos no pueden "
			+ "pasar de 100 g por cada 100 g.";

	private LimitesAlimento() {
	}

	/** Si la suma de los macros conocidos cabe en 100 g. Los desconocidos ({@code null}) no cuentan. */
	public static boolean sumaDeMacrosPosible(Double proteinas, Double carbohidratos, Double grasas) {
		double suma = Stream.of(proteinas, carbohidratos, grasas).filter(Objects::nonNull).mapToDouble(Double::doubleValue).sum();
		return suma <= MACROS_MAXIMOS_POR_100_GRAMOS;
	}
}
