package ec.kalo.compartido;

import java.util.List;

/**
 * Lo que cada módulo ofrece a la sincronización con el iPhone ({@code T} es el registro tal como viaja en JSON).
 * Los métodos se llaman dentro de la transacción de la sincronización, después de {@link BloqueoDeVersiones}.
 */
public interface Sincronizable<T> {

	String FALTA_ID = "Falta el id.";
	String FALTA_MODIFICADO_EN = "Falta modificadoEn.";

	/**
	 * Guarda los registros que llegan. Con un mismo id gana el {@code modificadoEn} más reciente; si gana el
	 * guardado (o empatan), se vuelve a marcar como cambiado para que baje al iPhone en la respuesta.
	 */
	void aplicar(List<T> registros);

	/** Lo que cambió después de esa versión, incluidos los borrados, ordenado por versión. */
	CambiosDesde<T> cambiosDesde(long version);
}
