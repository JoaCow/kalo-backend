package ec.kalo.compartido;

import java.net.InetAddress;
import java.net.UnknownHostException;

/** Si el backend escucha solo en esta Mac. Fuera de ella exige secreto de tokens y administrador. */
public final class DireccionDelServidor {

	private DireccionDelServidor() {
	}

	/** {@code server.address} (por defecto 127.0.0.1): verdadero solo si es una dirección de loopback. */
	public static boolean esSoloEstaMac(String direccion) {
		if (direccion == null || direccion.isBlank()) {
			return false;
		}
		try {
			return InetAddress.getByName(direccion).isLoopbackAddress();
		}
		catch (UnknownHostException noExiste) {
			return false;
		}
	}
}
