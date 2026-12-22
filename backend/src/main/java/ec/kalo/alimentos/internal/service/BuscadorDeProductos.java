package ec.kalo.alimentos.internal.service;

import java.util.Optional;

import ec.kalo.alimentos.internal.dto.Producto;

/**
 * Busca productos fuera del catálogo propio, por código de barras. El catálogo no sabe de dónde salen los datos
 * (inversión de dependencias, la "D" de SOLID): hoy es Open Food Facts; mañana podría ser otra fuente.
 */
public interface BuscadorDeProductos {

	/** Devuelve el producto, o vacío si no existe o no tiene calorías registradas. */
	Optional<Producto> buscarPorCodigoBarras(String codigoBarras);
}
