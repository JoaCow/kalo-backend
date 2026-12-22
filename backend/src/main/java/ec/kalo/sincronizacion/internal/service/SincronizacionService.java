package ec.kalo.sincronizacion.internal.service;

import ec.kalo.sincronizacion.SincronizacionDtos.Cambios;
import ec.kalo.sincronizacion.SincronizacionDtos.RespuestaSincronizacion;

/** La sincronización con el iPhone, para el controlador. No sabe nada de HTTP. */
public interface SincronizacionService {

	/** Valida todo, guarda lo que llega (todo o nada) y devuelve lo que cambió después de {@code desde}. */
	RespuestaSincronizacion sincronizar(long desde, Cambios llegados);
}
