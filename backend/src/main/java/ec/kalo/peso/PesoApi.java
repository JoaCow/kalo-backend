package ec.kalo.peso;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.ReglasDeSincronizacion;

/**
 * La única puerta del módulo de peso para los demás módulos: entra y sale solo por aquí, con
 * {@link PesoSincronizado}. Sigue las {@link ReglasDeSincronizacion}.
 */
public interface PesoApi {

	/** Guarda los pesos que llegan del iPhone. */
	void aplicarPesos(List<PesoSincronizado> pesos);

	/** Los pesos que cambiaron después de esa versión, incluidos los borrados. */
	CambiosDesde<PesoSincronizado> pesosDesde(long version);
}
