package ec.kalo.alimentos.internal.dto;

/**
 * Un producto envasado identificado por su código de barras. Es lo que devuelve {@code GET /alimentos}.
 *
 * @param proteinasPor100Gramos y los otros dos macros: g por 100 g, o {@code null} si no se conocen
 * @param cantidadEnvase contenido del envase en g o ml (1 ml cuenta como 1 g); {@code null} si no se conoce
 */
public record Producto(String codigoBarras, String nombre, double kcalPor100Gramos, Double proteinasPor100Gramos,
		Double carbohidratosPor100Gramos, Double grasasPor100Gramos, Double cantidadEnvase) {
}
