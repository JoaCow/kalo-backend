package ec.kalo.smartfit.internal.soap;

import java.util.ArrayList;
import java.util.List;

import ec.kalo.smartfit.internal.dto.SmartfitDtos.FilaSocio;
import ec.kalo.smartfit.internal.service.CargaService;
import ec.kalo.smartfit.internal.service.LoteInvalidoException;
import ec.kalo.smartfit.internal.soap.MensajesSoap.ConsultarCargaRequest;
import ec.kalo.smartfit.internal.soap.MensajesSoap.ConsultarCargaResponse;
import ec.kalo.smartfit.internal.soap.MensajesSoap.EnviarLoteRequest;
import ec.kalo.smartfit.internal.soap.MensajesSoap.EnviarLoteResponse;
import ec.kalo.smartfit.internal.soap.MensajesSoap.SocioXml;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.springframework.ws.soap.SoapHeaderElement;
import org.springframework.ws.soap.server.endpoint.annotation.SoapHeader;

/** Las dos operaciones del WSDL. Como un controlador: solo traduce SOAP ↔ DTO; las reglas están en {@link CargaService}. */
@Endpoint
public class SmartfitEndpoint {

	private static final String CREDENCIAL = "{" + ConfiguracionSoap.ESPACIO + "}credencial";

	private final CargaService cargas;
	private final CredencialSmartfit credencial;

	SmartfitEndpoint(CargaService cargas, CredencialSmartfit credencial) {
		this.cargas = cargas;
		this.credencial = credencial;
	}

	@PayloadRoot(namespace = ConfiguracionSoap.ESPACIO, localPart = "enviarLoteRequest")
	@ResponsePayload
	public EnviarLoteResponse enviarLote(@RequestPayload EnviarLoteRequest pedido,
			@SoapHeader(CREDENCIAL) SoapHeaderElement encabezado) {
		String sistema = credencial.verificar(encabezado);
		if (pedido.numeroLote == null) {
			throw new LoteInvalidoException("Falta el número de lote.");
		}
		return EnviarLoteResponse.de(cargas.procesarLote(pedido.cargaId, pedido.numeroLote,
				Boolean.TRUE.equals(pedido.ultimo), sistema, filas(pedido.socios)));
	}

	@PayloadRoot(namespace = ConfiguracionSoap.ESPACIO, localPart = "consultarCargaRequest")
	@ResponsePayload
	public ConsultarCargaResponse consultarCarga(@RequestPayload ConsultarCargaRequest pedido,
			@SoapHeader(CREDENCIAL) SoapHeaderElement encabezado) {
		credencial.verificar(encabezado);
		if (pedido.cargaId == null) {
			throw new LoteInvalidoException("Falta el id de la carga.");
		}
		return ConsultarCargaResponse.de(cargas.consultar(pedido.cargaId, CargaService.ERRORES_EN_LA_CONSULTA));
	}

	/** El número de línea es lo que permite decirle a SmartFit qué fila falló: sin él, el lote está mal armado. */
	private static List<FilaSocio> filas(List<SocioXml> socios) {
		if (socios == null) {
			return List.of();
		}
		List<FilaSocio> filas = new ArrayList<>(socios.size());
		for (int i = 0; i < socios.size(); i++) {
			SocioXml socio = socios.get(i);
			filas.add(new FilaSocio(linea(socio.linea, i + 1), socio.cedula, socio.nombre, socio.correo,
					socio.fechaNacimiento, socio.sexo, socio.estaturaCm, socio.pesoKg, socio.plan, socio.sedeCodigo));
		}
		return filas;
	}

	private static int linea(String texto, int posicion) {
		try {
			int linea = Integer.parseInt(texto == null ? "" : texto.strip());
			if (linea >= 1) {
				return linea;
			}
		}
		catch (NumberFormatException invalida) {
			// Se informa abajo.
		}
		throw new LoteInvalidoException("El socio " + posicion + " del lote no tiene un número de línea válido.");
	}
}
