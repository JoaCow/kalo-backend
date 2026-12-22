package ec.kalo.smartfit.internal.soap;

import java.util.List;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

import ec.kalo.smartfit.ResumenDeCarga;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.DetalleDeCarga;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ErrorDeFila;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ResultadoDeLote;

/**
 * Los mensajes del WSDL como clases de JAXB (Spring-WS los convierte desde y hacia XML). Los datos de cada socio son
 * texto a propósito: si un número viene mal escrito, JAXB lo convertiría en 0 sin avisar; así lo revisa la validación
 * y la fila se rechaza con su línea.
 */
final class MensajesSoap {

	private MensajesSoap() {
	}

	@XmlRootElement(name = "enviarLoteRequest")
	@XmlAccessorType(XmlAccessType.FIELD)
	public static class EnviarLoteRequest {

		Long cargaId;
		Integer numeroLote;
		Boolean ultimo;
		@XmlElementWrapper(name = "socios")
		@XmlElement(name = "socio")
		List<SocioXml> socios;
	}

	@XmlAccessorType(XmlAccessType.FIELD)
	public static class SocioXml {

		String linea;
		String cedula;
		String nombre;
		String correo;
		String fechaNacimiento;
		String sexo;
		String estaturaCm;
		String pesoKg;
		String plan;
		String sedeCodigo;
	}

	@XmlAccessorType(XmlAccessType.FIELD)
	@XmlType(propOrder = { "linea", "motivo" })
	public static class ErrorXml {

		int linea;
		String motivo;

		static ErrorXml de(ErrorDeFila error) {
			ErrorXml xml = new ErrorXml();
			xml.linea = error.linea();
			xml.motivo = error.motivo();
			return xml;
		}
	}

	@XmlRootElement(name = "enviarLoteResponse")
	@XmlAccessorType(XmlAccessType.FIELD)
	@XmlType(propOrder = { "cargaId", "insertadas", "duplicadas", "rechazadas", "errores" })
	public static class EnviarLoteResponse {

		long cargaId;
		int insertadas;
		int duplicadas;
		int rechazadas;
		@XmlElementWrapper(name = "errores", required = true)
		@XmlElement(name = "error")
		List<ErrorXml> errores;

		static EnviarLoteResponse de(ResultadoDeLote resultado) {
			EnviarLoteResponse xml = new EnviarLoteResponse();
			xml.cargaId = resultado.cargaId();
			xml.insertadas = resultado.insertadas();
			xml.duplicadas = resultado.duplicadas();
			xml.rechazadas = resultado.rechazadas();
			xml.errores = resultado.errores().stream().map(ErrorXml::de).toList();
			return xml;
		}
	}

	@XmlRootElement(name = "consultarCargaRequest")
	@XmlAccessorType(XmlAccessType.FIELD)
	public static class ConsultarCargaRequest {

		Long cargaId;
	}

	@XmlRootElement(name = "consultarCargaResponse")
	@XmlAccessorType(XmlAccessType.FIELD)
	@XmlType(propOrder = { "cargaId", "estado", "inicio", "fin", "total", "insertadas", "duplicadas", "rechazadas",
			"errores" })
	public static class ConsultarCargaResponse {

		long cargaId;
		String estado;
		String inicio;
		String fin;
		int total;
		int insertadas;
		int duplicadas;
		int rechazadas;
		@XmlElementWrapper(name = "errores", required = true)
		@XmlElement(name = "error")
		List<ErrorXml> errores;

		static ConsultarCargaResponse de(DetalleDeCarga detalle) {
			ResumenDeCarga carga = detalle.carga();
			ConsultarCargaResponse xml = new ConsultarCargaResponse();
			xml.cargaId = carga.id();
			xml.estado = carga.estado();
			xml.inicio = carga.inicio().toString();
			xml.fin = carga.fin() == null ? null : carga.fin().toString();
			xml.total = carga.total();
			xml.insertadas = carga.insertadas();
			xml.duplicadas = carga.duplicadas();
			xml.rechazadas = carga.rechazadas();
			xml.errores = detalle.errores().stream().map(ErrorXml::de).toList();
			return xml;
		}
	}
}
