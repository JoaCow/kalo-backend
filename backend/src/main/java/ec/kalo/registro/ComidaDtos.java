package ec.kalo.registro;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/** Lo que entra y sale por HTTP en el módulo de registro (la entidad nunca sale directo). */
final class ComidaDtos {

	/** Los usan también {@link ComidaSincronizada}, para que las dos entradas validen igual. */
	static final String NOMBRE_VACIO = "Escribe el nombre de la comida.";
	static final String NOMBRE_LARGO = "El nombre puede tener como máximo " + ReglasComida.LONGITUD_MAXIMA_NOMBRE + " caracteres.";
	static final String FALTAN_KCAL = "Faltan las kcal por 100 g.";
	static final String KCAL_NEGATIVAS = "Las kcal por 100 g no pueden ser negativas.";
	static final String KCAL_MAXIMAS = "Las kcal por 100 g pueden ser como máximo " + ReglasComida.KCAL_MAXIMAS_POR_100_GRAMOS + ".";
	static final String FALTAN_GRAMOS = "Faltan los gramos.";
	static final String GRAMOS_MINIMOS = "Los gramos deben ser mayores que 0.";
	static final String GRAMOS_MAXIMOS = "Los gramos pueden ser como máximo " + ReglasComida.GRAMOS_MAXIMOS + ".";
	static final String EN_EL_FUTURO = "La comida no puede estar en el futuro.";

	private ComidaDtos() {
	}

	/** Datos para registrar una comida. Si no viene {@code consumidaEn}, se usa la hora actual. */
	record NuevaComida(
			@NotBlank(message = NOMBRE_VACIO)
			@Size(max = ReglasComida.LONGITUD_MAXIMA_NOMBRE, message = NOMBRE_LARGO)
			String nombre,

			@NotNull(message = FALTAN_KCAL)
			@DecimalMin(value = "0", message = KCAL_NEGATIVAS)
			@DecimalMax(value = ReglasComida.KCAL_MAXIMAS_POR_100_GRAMOS, message = KCAL_MAXIMAS)
			Double kcalPor100Gramos,

			@NotNull(message = FALTAN_GRAMOS)
			@DecimalMin(value = "0", inclusive = false, message = GRAMOS_MINIMOS)
			@DecimalMax(value = ReglasComida.GRAMOS_MAXIMOS, message = GRAMOS_MAXIMOS)
			Double gramos,

			@PastOrPresent(message = EN_EL_FUTURO)
			LocalDateTime consumidaEn) {
	}

	record ComidaRespuesta(Long id, String nombre, double kcalPor100Gramos, double gramos, double calorias,
			LocalDateTime consumidaEn) {

		static ComidaRespuesta desde(Comida comida) {
			return new ComidaRespuesta(comida.getId(), comida.getNombre(), comida.getKcalPor100Gramos(),
					comida.getGramos(), comida.calorias(), comida.getConsumidaEn());
		}
	}

	record ResumenDelDia(LocalDate fecha, double totalCalorias, List<ComidaRespuesta> comidas) {
	}
}
