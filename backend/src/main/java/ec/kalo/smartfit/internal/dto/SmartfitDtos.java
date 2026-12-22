package ec.kalo.smartfit.internal.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ec.kalo.smartfit.ResumenDeCarga;

/** Lo que circula dentro del módulo y sale por REST. Los mensajes SOAP están en {@code internal.soap}. */
public final class SmartfitDtos {

	private SmartfitDtos() {
	}

	/** Una fila tal como llega (todo texto): {@code linea} es su número en el archivo de SmartFit. */
	public record FilaSocio(int linea, String cedula, String nombre, String correo, String fechaNacimiento, String sexo,
			String estaturaCm, String pesoKg, String plan, String sedeCodigo) {
	}

	/** Una fila que pasó la validación, lista para insertar. */
	public record SocioValido(String cedula, String nombre, String correo, LocalDate fechaNacimiento, String sexo,
			int estaturaCm, BigDecimal pesoKg, String plan, long sedeId) {
	}

	/** Una fila rechazada, con su línea y el motivo en español. */
	public record ErrorDeFila(int linea, String motivo) {
	}

	/** El resultado de validar una fila: o un socio válido o un error (nunca los dos). */
	public record ResultadoDeFila(SocioValido socio, ErrorDeFila error) {

		public boolean esValida() {
			return socio != null;
		}
	}

	/** Lo que devuelve un lote: los rechazados con su línea; los duplicados solo se cuentan. */
	public record ResultadoDeLote(long cargaId, int insertadas, int duplicadas, int rechazadas, List<ErrorDeFila> errores) {
	}

	/** Una carga con una página de sus errores (el total de errores va en {@code X-Total-Count}). */
	public record DetalleDeCarga(ResumenDeCarga carga, List<ErrorDeFila> errores) {
	}

	/** Un socio para la lista del administrador. */
	public record SocioRespuesta(long id, String cedula, String nombre, String correo, LocalDate fechaNacimiento,
			String sexo, int estaturaCm, BigDecimal pesoKg, String plan, String sede, long cargaId) {
	}
}
