package ec.kalo.alimentos;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.ReglasDeSincronizacion;

/**
 * La única puerta del módulo de alimentos para los demás módulos: entra y sale solo por aquí, con
 * {@link ProductoSincronizado}. La sincronización sigue las {@link ReglasDeSincronizacion}.
 */
public interface AlimentosApi {

	/** Si el producto está guardado en el catálogo propio (no busca en internet). */
	boolean existeProductoPropio(String codigoBarras);

	/** Guarda los productos que llegan del iPhone en el catálogo propio. Los productos no se borran. */
	void aplicarProductos(List<ProductoSincronizado> productos);

	/** Los productos que cambiaron después de esa versión. */
	CambiosDesde<ProductoSincronizado> productosDesde(long version);

	/** El mensaje de error cuando una comida apunta a un producto que no está en el catálogo propio. */
	static String productoInexistente(String codigoBarras) {
		return "El producto " + codigoBarras + " no existe.";
	}
}
