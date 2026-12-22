package ec.kalo.smartfit;

import java.util.Optional;

/** La única puerta del módulo de SmartFit para los demás módulos. */
public interface SmartfitApi {

	/** El resumen de una carga, o vacío si no existe. */
	Optional<ResumenDeCarga> carga(long id);
}
