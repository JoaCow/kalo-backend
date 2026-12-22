package ec.kalo.alimentos.internal.service;

import java.util.Optional;

import ec.kalo.alimentos.internal.dto.AlimentosDtos.DatosProducto;
import ec.kalo.alimentos.internal.dto.Producto;

/** El catálogo de alimentos, para el controlador. No sabe nada de HTTP. */
public interface CatalogoService {

	/** Busca primero en el catálogo propio y después en internet; vacío si no existe o no tiene calorías. */
	Optional<Producto> buscarPorCodigoBarras(String codigoBarras);

	/** Guarda el producto en el catálogo propio, o lo reemplaza si el código ya estaba. */
	Producto guardar(String codigoBarras, DatosProducto datos);
}
