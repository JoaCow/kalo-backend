package ec.kalo.smartfit.internal.service;

/**
 * La cédula de identidad ecuatoriana (persona natural): 10 dígitos; los dos primeros son la provincia (01 a 24, o 30
 * para quienes se inscribieron en el exterior), el tercero es menor que 6 y el décimo es el dígito verificador
 * (módulo 10).
 */
public final class Cedula {

	private static final int LARGO = 10;
	private static final int PROVINCIAS = 24;
	private static final int EXTERIOR = 30;
	private static final int TERCER_DIGITO_MAXIMO = 5;
	private static final int MODULO = 10;

	private Cedula() {
	}

	/**
	 * Algoritmo del dígito verificador: los nueve primeros dígitos se multiplican, alternando, por 2 y 1 (empezando
	 * por 2); si un producto pasa de 9 se le resta 9. El verificador es lo que le falta a la suma para llegar a la
	 * decena siguiente (0 si la suma ya es una decena).
	 */
	public static boolean esValida(String cedula) {
		if (cedula == null || cedula.length() != LARGO || !cedula.chars().allMatch(Character::isDigit)) {
			return false;
		}
		int provincia = Integer.parseInt(cedula.substring(0, 2));
		if ((provincia < 1 || provincia > PROVINCIAS) && provincia != EXTERIOR) {
			return false;
		}
		if (digito(cedula, 2) > TERCER_DIGITO_MAXIMO) {
			return false;
		}
		int suma = 0;
		for (int i = 0; i < LARGO - 1; i++) {
			int producto = digito(cedula, i) * (i % 2 == 0 ? 2 : 1);
			suma += producto > 9 ? producto - 9 : producto;
		}
		int verificador = (MODULO - suma % MODULO) % MODULO;
		return verificador == digito(cedula, LARGO - 1);
	}

	private static int digito(String cedula, int posicion) {
		return cedula.charAt(posicion) - '0';
	}
}
