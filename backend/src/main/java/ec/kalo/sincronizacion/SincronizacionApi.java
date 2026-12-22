package ec.kalo.sincronizacion;

import ec.kalo.sincronizacion.SincronizacionDtos.Cambios;
import ec.kalo.sincronizacion.SincronizacionDtos.RespuestaSincronizacion;

/**
 * La única puerta del módulo de sincronización: recibe los {@link Cambios} del iPhone y devuelve lo que cambió en
 * la Mac. Hoy solo la usa su propio controlador.
 */
public interface SincronizacionApi {

	RespuestaSincronizacion sincronizar(long desde, Cambios llegados);
}
