package ec.kalo.alimentos;

import java.util.Optional;

/**
 * Busca productos por código de barras. Quien lo usa no sabe de dónde salen los datos (inversión de
 * dependencias, la "D" de SOLID): hoy son el catálogo propio y Open Food Facts; mañana podría ser otra fuente.
 */
public interface BuscadorDeProductos {

	/** Devuelve el producto, o vacío si no existe o no tiene calorías registradas. */
	Optional<Producto> buscarPorCodigoBarras(String codigoBarras);
}
