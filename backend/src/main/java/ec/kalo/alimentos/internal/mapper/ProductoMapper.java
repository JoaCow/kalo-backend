package ec.kalo.alimentos.internal.mapper;

import ec.kalo.alimentos.ProductoSincronizado;
import ec.kalo.alimentos.internal.dto.Producto;
import ec.kalo.alimentos.internal.entity.ProductoPropio;

/** Convierte entre la entidad {@link ProductoPropio} y los DTO del módulo. */
public final class ProductoMapper {

	private ProductoMapper() {
	}

	/** Un producto nuevo que llega del iPhone. */
	public static ProductoPropio nuevo(ProductoSincronizado datos) {
		ProductoPropio producto = new ProductoPropio(datos.codigoBarras(), datos.nombre(), datos.kcalPor100Gramos(),
				datos.cantidadEnvase(), datos.modificadoEn());
		producto.ponerMacrosYPorcion(datos.proteinasPor100Gramos(), datos.carbohidratosPor100Gramos(),
				datos.grasasPor100Gramos(), datos.porcionGramos());
		return producto;
	}

	/** Un producto que llega del iPhone y gana al guardado: lo reemplaza entero. */
	public static void actualizar(ProductoPropio producto, ProductoSincronizado datos) {
		producto.reemplazar(datos.nombre(), datos.kcalPor100Gramos(), datos.cantidadEnvase(), datos.modificadoEn());
		producto.ponerMacrosYPorcion(datos.proteinasPor100Gramos(), datos.carbohidratosPor100Gramos(),
				datos.grasasPor100Gramos(), datos.porcionGramos());
	}

	public static Producto aProducto(ProductoPropio producto) {
		return new Producto(producto.getCodigoBarras(), producto.getNombre(), producto.getKcalPor100Gramos(),
				producto.getProteinasPor100Gramos(), producto.getCarbohidratosPor100Gramos(),
				producto.getGrasasPor100Gramos(), producto.getCantidadEnvase());
	}

	public static ProductoSincronizado aSincronizado(ProductoPropio producto) {
		return new ProductoSincronizado(producto.getCodigoBarras(), producto.getNombre(), producto.getKcalPor100Gramos(),
				producto.getProteinasPor100Gramos(), producto.getCarbohidratosPor100Gramos(),
				producto.getGrasasPor100Gramos(), producto.getCantidadEnvase(), producto.getPorcionGramos(),
				producto.getModificadoEn());
	}
}
