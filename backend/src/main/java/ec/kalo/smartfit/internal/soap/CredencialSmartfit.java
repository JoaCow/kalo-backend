package ec.kalo.smartfit.internal.soap;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import javax.xml.transform.dom.DOMSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.ws.soap.SoapHeaderElement;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Revisa el encabezado {@code <credencial><sistema>smartfit</sistema><clave>…</clave></credencial>}. La clave sale de
 * {@code KALO_SMARTFIT_CLAVE}, se compara en tiempo constante y nunca va al log ni a la respuesta.
 */
@Component
class CredencialSmartfit {

	static final String SISTEMA = "smartfit";
	static final String CREDENCIAL_INVALIDA = "Falta la credencial de SmartFit o no es correcta.";

	private static final Logger log = LoggerFactory.getLogger(CredencialSmartfit.class);

	/** Vacía si no se configuró: entonces ninguna credencial sirve. */
	private final byte[] clave;

	CredencialSmartfit(@Value("${KALO_SMARTFIT_CLAVE:}") String clave) {
		this.clave = clave.getBytes(StandardCharsets.UTF_8);
		if (this.clave.length == 0) {
			log.warn("Sin KALO_SMARTFIT_CLAVE: el servicio SOAP de SmartFit rechaza todas las cargas.");
		}
	}

	/** Devuelve el sistema que envía (para anotarlo en la carga) o lanza {@link CredencialInvalidaException}. */
	String verificar(SoapHeaderElement encabezado) {
		if (encabezado == null || clave.length == 0 || !(encabezado.getSource() instanceof DOMSource fuente)
				|| !(fuente.getNode() instanceof Element credencial)) {
			throw new CredencialInvalidaException(CREDENCIAL_INVALIDA);
		}
		String sistema = hijo(credencial, "sistema");
		byte[] recibida = hijo(credencial, "clave").getBytes(StandardCharsets.UTF_8);
		boolean claveCorrecta = MessageDigest.isEqual(recibida, clave);
		if (!SISTEMA.equals(sistema) || !claveCorrecta) {
			throw new CredencialInvalidaException(CREDENCIAL_INVALIDA);
		}
		return sistema;
	}

	private static String hijo(Element padre, String nombre) {
		for (Node nodo = padre.getFirstChild(); nodo != null; nodo = nodo.getNextSibling()) {
			if (nodo instanceof Element elemento && nombre.equals(elemento.getLocalName())) {
				return elemento.getTextContent().strip();
			}
		}
		return "";
	}
}
