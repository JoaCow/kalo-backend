package ec.kalo.ajustes;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.ReglasDeSincronizacion;

/**
 * La única puerta del módulo de ajustes para los demás módulos: entra y sale solo por aquí, con
 * {@link AjustesSincronizados}. Sigue las {@link ReglasDeSincronizacion}; cada usuario tiene un solo registro.
 */
public interface AjustesApi {

	/** Guarda los ajustes que llegan del iPhone, comparándolos con el registro del usuario actual. */
	void aplicarAjustes(List<AjustesSincronizados> ajustes);

	/** 0 o 1 registro: si nunca se guardaron ajustes, no inventa unos por defecto. */
	CambiosDesde<AjustesSincronizados> ajustesDesde(long version);
}
