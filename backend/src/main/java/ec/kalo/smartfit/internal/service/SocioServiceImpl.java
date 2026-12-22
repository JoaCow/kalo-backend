package ec.kalo.smartfit.internal.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import ec.kalo.smartfit.internal.dto.SmartfitDtos.ErrorDeFila;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.FilaSocio;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ResultadoDeFila;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.SocioRespuesta;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.SocioValido;
import ec.kalo.smartfit.internal.repository.SocioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Valida cada fila sin lanzar excepciones: junta todos los problemas de la fila en un solo motivo. */
@Service
class SocioServiceImpl implements SocioService {

	private final SocioRepository socios;

	SocioServiceImpl(SocioRepository socios) {
		this.socios = socios;
	}

	@Override
	public ResultadoDeFila validar(FilaSocio fila, Map<String, Long> sedes) {
		List<String> problemas = new ArrayList<>();
		String cedula = texto(fila.cedula());
		if (cedula.isEmpty()) {
			problemas.add("falta la cédula");
		}
		else if (!Cedula.esValida(cedula)) {
			problemas.add("cédula inválida");
		}
		String nombre = texto(fila.nombre());
		if (nombre.length() < ReglasDeSocio.NOMBRE_MINIMO || nombre.length() > ReglasDeSocio.NOMBRE_MAXIMO) {
			problemas.add("el nombre debe tener de " + ReglasDeSocio.NOMBRE_MINIMO + " a " + ReglasDeSocio.NOMBRE_MAXIMO
					+ " caracteres");
		}
		String correo = texto(fila.correo()).toLowerCase(Locale.ROOT);
		if (correo.length() > ReglasDeSocio.CORREO_MAXIMO || !correo.matches(ReglasDeSocio.PATRON_CORREO)) {
			problemas.add("correo inválido");
		}
		LocalDate nacimiento = fecha(texto(fila.fechaNacimiento()), problemas);
		String sexo = texto(fila.sexo());
		if (!sexo.matches(ReglasDeSocio.SEXOS)) {
			problemas.add("el sexo debe ser masculino o femenino");
		}
		Integer estatura = entero(texto(fila.estaturaCm()), ReglasDeSocio.ESTATURA_MINIMA_CM,
				ReglasDeSocio.ESTATURA_MAXIMA_CM, "la estatura", "cm", problemas);
		BigDecimal peso = peso(texto(fila.pesoKg()), problemas);
		String plan = texto(fila.plan());
		if (!plan.matches(ReglasDeSocio.PLANES)) {
			problemas.add("el plan debe ser smart o black");
		}
		Long sede = sedes.get(texto(fila.sedeCodigo()));
		if (sede == null) {
			problemas.add("la sede no existe");
		}
		if (!problemas.isEmpty()) {
			return new ResultadoDeFila(null, new ErrorDeFila(fila.linea(), motivo(problemas)));
		}
		return new ResultadoDeFila(new SocioValido(cedula, nombre, correo, nacimiento, sexo, estatura, peso, plan, sede),
				null);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<SocioRespuesta> buscar(String texto, Pageable pagina) {
		return socios.buscar(texto == null ? "" : texto.strip(), pagina);
	}

	private static LocalDate fecha(String texto, List<String> problemas) {
		try {
			LocalDate fecha = LocalDate.parse(texto);
			int edad = Period.between(fecha, LocalDate.now()).getYears();
			if (edad < ReglasDeSocio.EDAD_MINIMA || edad > ReglasDeSocio.EDAD_MAXIMA) {
				problemas.add("la fecha de nacimiento debe dar una edad de " + ReglasDeSocio.EDAD_MINIMA + " a "
						+ ReglasDeSocio.EDAD_MAXIMA + " años");
			}
			return fecha;
		}
		catch (DateTimeParseException invalida) {
			problemas.add("fecha de nacimiento inválida (usa AAAA-MM-DD)");
			return null;
		}
	}

	private static Integer entero(String texto, int minimo, int maximo, String campo, String unidad,
			List<String> problemas) {
		try {
			int valor = Integer.parseInt(texto);
			if (valor >= minimo && valor <= maximo) {
				return valor;
			}
		}
		catch (NumberFormatException invalido) {
			// Se informa igual que un valor fuera de rango.
		}
		problemas.add(campo + " debe ser un número entero de " + minimo + " a " + maximo + " " + unidad);
		return null;
	}

	private static BigDecimal peso(String texto, List<String> problemas) {
		try {
			BigDecimal peso = new BigDecimal(texto);
			if (peso.scale() <= ReglasDeSocio.DECIMALES_DEL_PESO
					&& peso.compareTo(BigDecimal.valueOf(ReglasDeSocio.PESO_MINIMO_KG)) >= 0
					&& peso.compareTo(BigDecimal.valueOf(ReglasDeSocio.PESO_MAXIMO_KG)) <= 0) {
				return peso;
			}
		}
		catch (NumberFormatException invalido) {
			// Se informa igual que un valor fuera de rango.
		}
		problemas.add("el peso debe estar entre " + ReglasDeSocio.PESO_MINIMO_KG + " y " + ReglasDeSocio.PESO_MAXIMO_KG
				+ " kg, con dos decimales como máximo");
		return null;
	}

	private static String texto(String valor) {
		return valor == null ? "" : valor.strip();
	}

	/** "Cédula inválida; correo inválido", recortado a lo que cabe en la base. */
	private static String motivo(List<String> problemas) {
		String motivo = String.join("; ", problemas);
		motivo = Character.toUpperCase(motivo.charAt(0)) + motivo.substring(1) + ".";
		return motivo.length() <= ReglasDeSocio.MOTIVO_MAXIMO ? motivo
				: motivo.substring(0, ReglasDeSocio.MOTIVO_MAXIMO - 1) + "…";
	}
}
