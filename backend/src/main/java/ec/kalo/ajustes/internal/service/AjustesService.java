package ec.kalo.ajustes.internal.service;

import ec.kalo.ajustes.AjustesSincronizados;

/** Los ajustes del usuario actual, para el controlador. No sabe nada de HTTP. */
public interface AjustesService {

	/** Los ajustes guardados; si nunca se guardaron, {@link ec.kalo.compartido.RecursoNoEncontradoException}. */
	AjustesSincronizados obtener();

	/** Guarda con la misma regla que la sincronización (gana el {@code modificadoEn} más reciente) y devuelve los que quedan. */
	AjustesSincronizados guardar(AjustesSincronizados ajustes);
}
