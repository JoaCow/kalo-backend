package ec.kalo.compartido;

/**
 * Reglas comunes de la sincronización con el iPhone, que cada módulo aplica a lo suyo a través de su API:
 * <ul>
 * <li>Con un mismo id gana el {@code modificadoEn} más reciente. Si gana el guardado (o empatan), se vuelve a marcar
 * como cambiado para que baje al iPhone en la respuesta.</li>
 * <li>"Lo que cambió desde una versión" incluye los borrados y va ordenado por versión ({@link CambiosDesde}).</li>
 * <li>Todo corre dentro de la transacción de la sincronización, después de {@link BloqueoDeVersiones}.</li>
 * </ul>
 */
public final class ReglasDeSincronizacion {

	public static final String FALTA_ID = "Falta el id.";
	public static final String FALTA_MODIFICADO_EN = "Falta modificadoEn.";

	private ReglasDeSincronizacion() {
	}
}
