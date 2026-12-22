package ec.kalo.smartfit.internal.soap;

import java.util.Locale;

import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.smartfit.internal.service.LoteInvalidoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.oxm.XmlMappingException;
import org.springframework.stereotype.Component;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.server.EndpointExceptionResolver;
import org.springframework.ws.soap.SoapBody;
import org.springframework.ws.soap.SoapMessage;

/**
 * Convierte los errores en SOAP Faults en español. Reemplaza a los de Spring-WS, que pondrían el mensaje interno de
 * la excepción (podría llevar SQL o datos de socios). Los errores de quien envía son "Client"; los nuestros, "Server",
 * con un texto genérico.
 */
@Component
class TraductorDeFallas implements EndpointExceptionResolver {

	static final String NO_SIGUE_EL_CONTRATO = "El mensaje no sigue el contrato del servicio (ver /ws/smartfit.wsdl).";
	static final String ERROR_INTERNO = "No se pudo procesar el mensaje. Intenta otra vez más tarde.";
	private static final Locale ESPANOL = Locale.of("es");
	private static final Logger log = LoggerFactory.getLogger(TraductorDeFallas.class);

	@Override
	public boolean resolveException(MessageContext contexto, Object endpoint, Exception excepcion) {
		SoapBody cuerpo = ((SoapMessage) contexto.getResponse()).getSoapBody();
		if (excepcion instanceof CredencialInvalidaException || excepcion instanceof LoteInvalidoException
				|| excepcion instanceof RecursoNoEncontradoException) {
			cuerpo.addClientOrSenderFault(excepcion.getMessage(), ESPANOL);
		}
		else if (excepcion instanceof XmlMappingException) {
			cuerpo.addClientOrSenderFault(NO_SIGUE_EL_CONTRATO, ESPANOL);
		}
		else {
			// Solo el tipo: el mensaje de una excepción de la base puede traer datos de socios.
			log.error("Falló una petición SOAP de SmartFit ({})", excepcion.getClass().getName());
			cuerpo.addServerOrReceiverFault(ERROR_INTERNO, ESPANOL);
		}
		return true;
	}
}
