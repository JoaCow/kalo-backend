package ec.kalo.reconocimiento;

import java.util.List;

/** Lo que devuelve el reconocimiento: solo datos ya revisados, con los totales calculados por el backend. Es parte de la API del módulo. */
public final class ReconocimientoDtos {

	private ReconocimientoDtos() {
	}

	/** {@code puntajeSalud} es {@code null} si la IA no dio uno válido; {@code fuente} es "gemini" o "apple". */
	public record Reconocimiento(String plato, List<AlimentoReconocido> alimentos, int kcal, double proteinas,
			double carbohidratos, double grasas, Integer puntajeSalud, String fuente) {

		public boolean tieneAlimentos() {
			return !alimentos.isEmpty();
		}
	}

	/** {@code punto} es el centro del alimento en la foto (de 0 a 1, desde arriba a la izquierda), o {@code null}. */
	public record AlimentoReconocido(String nombre, int gramos, int kcal, double proteinas, double carbohidratos,
			double grasas, Punto punto) {
	}

	public record Punto(double x, double y) {
	}
}
