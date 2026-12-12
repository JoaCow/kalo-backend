package ec.kalo.compartido;

/** Se lanza cuando falla un servicio de terceros (p. ej. Open Food Facts); la API responde 503. */
public class ServicioExternoNoDisponibleException extends RuntimeException {

	public ServicioExternoNoDisponibleException(String mensaje, Throwable causa) {
		super(mensaje, causa);
	}
}
