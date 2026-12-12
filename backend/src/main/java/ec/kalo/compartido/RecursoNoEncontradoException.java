package ec.kalo.compartido;

/** Se lanza cuando lo que se busca no existe; la API responde 404. */
public class RecursoNoEncontradoException extends RuntimeException {

	public RecursoNoEncontradoException(String mensaje) {
		super(mensaje);
	}
}
