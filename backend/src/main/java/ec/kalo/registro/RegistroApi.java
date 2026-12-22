package ec.kalo.registro;

import java.util.List;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.ReglasDeSincronizacion;

/**
 * La única puerta del registro de comidas para los demás módulos: entra y sale solo por aquí, con
 * {@link ComidaSincronizada}. Sigue las {@link ReglasDeSincronizacion}.
 */
public interface RegistroApi {

	/** Guarda las comidas que llegan del iPhone. Sus productos ya deben estar en el catálogo propio. */
	void aplicarComidas(List<ComidaSincronizada> comidas);

	/** Las comidas que cambiaron después de esa versión, incluidas las borradas. */
	CambiosDesde<ComidaSincronizada> comidasDesde(long version);
}
