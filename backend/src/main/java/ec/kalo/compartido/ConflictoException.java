package ec.kalo.compartido;

/** Lo pedido choca con datos que ya existen o con una regla de negocio: 409. */
public class ConflictoException extends RuntimeException {

	public ConflictoException(String mensaje) {
		super(mensaje);
	}
}
