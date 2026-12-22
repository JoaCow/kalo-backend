package ec.kalo.reconocimiento.internal.service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import ec.kalo.compartido.DatosInvalidosException;
import ec.kalo.reconocimiento.internal.motor.PlatoIa;
import ec.kalo.reconocimiento.internal.motor.PlatoIa.AlimentoIa;
import ec.kalo.reconocimiento.internal.motor.PlatoIa.PuntoIa;
import ec.kalo.reconocimiento.ReconocimientoDtos.AlimentoReconocido;
import ec.kalo.reconocimiento.ReconocimientoDtos.Punto;
import ec.kalo.reconocimiento.ReconocimientoDtos.Reconocimiento;

/** Revisa la foto que llega y lo que responde la IA. No confía en nada de la IA: lo que no cumple se descarta. */
public final class ReglasReconocimiento {

	public static final int BYTES_MAXIMOS_FOTO = 2 * 1024 * 1024;
	public static final String FALTA_LA_FOTO = "Falta la foto (campo «foto»).";
	public static final String NO_ES_JPEG = "La foto debe ser un JPEG.";
	public static final String FOTO_GRANDE = "La foto debe pesar 2 MB o menos.";

	static final int ALIMENTOS_MAXIMOS = 15;
	static final int LONGITUD_MAXIMA_NOMBRE = 100;
	static final double GRAMOS_MINIMOS = 1;
	static final double GRAMOS_MAXIMOS = 2000;
	static final double KCAL_MAXIMAS = 5000;
	static final int PUNTAJE_MINIMO = 1;
	static final int PUNTAJE_MAXIMO = 10;

	private ReglasReconocimiento() {
	}

	/** Revisa los bytes y no la extensión: todo JPEG empieza con FF D8 FF. */
	static void validarFoto(byte[] foto) {
		if (foto == null || foto.length == 0) {
			throw new DatosInvalidosException(FALTA_LA_FOTO);
		}
		if (foto.length > BYTES_MAXIMOS_FOTO) {
			throw new DatosInvalidosException(FOTO_GRANDE);
		}
		if (foto.length < 3 || foto[0] != (byte) 0xFF || foto[1] != (byte) 0xD8 || foto[2] != (byte) 0xFF) {
			throw new DatosInvalidosException(NO_ES_JPEG);
		}
	}

	/**
	 * Se queda con los alimentos válidos (como máximo 15) y calcula los totales sumándolos. Gramos y kcal se
	 * redondean a enteros, y los macros a un decimal; los totales salen de los valores ya redondeados.
	 */
	static Reconocimiento revisar(PlatoIa plato, String fuente) {
		List<AlimentoReconocido> alimentos = Stream.ofNullable(plato.alimentos())
			.flatMap(List::stream)
			.filter(Objects::nonNull)
			.filter(ReglasReconocimiento::esValido)
			.limit(ALIMENTOS_MAXIMOS)
			.map(ReglasReconocimiento::convertir)
			.toList();
		int kcal = alimentos.stream().mapToInt(AlimentoReconocido::kcal).sum();
		double proteinas = unDecimal(alimentos.stream().mapToDouble(AlimentoReconocido::proteinas).sum());
		double carbohidratos = unDecimal(alimentos.stream().mapToDouble(AlimentoReconocido::carbohidratos).sum());
		double grasas = unDecimal(alimentos.stream().mapToDouble(AlimentoReconocido::grasas).sum());
		return new Reconocimiento(nombreDelPlato(plato.plato(), alimentos), alimentos, kcal, proteinas, carbohidratos,
				grasas, puntaje(plato.puntajeSalud()), fuente);
	}

	private static boolean esValido(AlimentoIa alimento) {
		return nombreValido(alimento.nombre())
				&& entre(alimento.gramos(), GRAMOS_MINIMOS, GRAMOS_MAXIMOS)
				&& entre(alimento.kcal(), 0, KCAL_MAXIMAS)
				&& entre(alimento.proteinas(), 0, Double.MAX_VALUE)
				&& entre(alimento.carbohidratos(), 0, Double.MAX_VALUE)
				&& entre(alimento.grasas(), 0, Double.MAX_VALUE)
				&& (alimento.punto() == null || puntoValido(alimento.punto()));
	}

	private static boolean puntoValido(PuntoIa punto) {
		return entre(punto.x(), 0, 1) && entre(punto.y(), 0, 1);
	}

	private static AlimentoReconocido convertir(AlimentoIa alimento) {
		Punto punto = alimento.punto() == null ? null : new Punto(alimento.punto().x(), alimento.punto().y());
		return new AlimentoReconocido(alimento.nombre().strip(), (int) Math.round(alimento.gramos()),
				(int) Math.round(alimento.kcal()), unDecimal(alimento.proteinas()), unDecimal(alimento.carbohidratos()),
				unDecimal(alimento.grasas()), punto);
	}

	/** Si la IA no da un nombre de plato usable, se usa el del primer alimento. */
	private static String nombreDelPlato(String nombre, List<AlimentoReconocido> alimentos) {
		if (nombreValido(nombre)) {
			return nombre.strip();
		}
		return alimentos.isEmpty() ? null : alimentos.getFirst().nombre();
	}

	private static Integer puntaje(Integer puntaje) {
		return puntaje != null && puntaje >= PUNTAJE_MINIMO && puntaje <= PUNTAJE_MAXIMO ? puntaje : null;
	}

	private static boolean nombreValido(String nombre) {
		return nombre != null && !nombre.isBlank() && nombre.strip().length() <= LONGITUD_MAXIMA_NOMBRE;
	}

	/** {@code NaN} e infinito no pasan, porque ninguna comparación con ellos es verdadera. */
	private static boolean entre(Double valor, double minimo, double maximo) {
		return valor != null && valor >= minimo && valor <= maximo && Double.isFinite(valor);
	}

	private static double unDecimal(double valor) {
		return Math.round(valor * 10) / 10.0;
	}
}
