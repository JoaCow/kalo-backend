package ec.kalo.compartido;

/** Se lanza cuando los datos no son válidos y el mensaje ya dice cuál falló; la API responde 400. */
public class DatosInvalidosException extends RuntimeException {

	public DatosInvalidosException(String mensaje) {
		super(mensaje);
	}
}
