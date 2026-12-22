package ec.kalo.peso.internal.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

/** Lo que entra y sale por HTTP en el módulo de peso, y sus mensajes. */
public final class PesoDtos {

	/** Límites razonables para una persona adulta; deben coincidir con schema.sql. */
	public static final String KILOS_MINIMOS = "20";
	public static final String KILOS_MAXIMOS = "400";
	/** Los usa también {@link ec.kalo.peso.PesoSincronizado}, para que las dos entradas validen igual. */
	public static final String FALTA_EL_PESO = "Falta el peso en kg.";
	public static final String FUERA_DE_RANGO = "El peso debe estar entre " + KILOS_MINIMOS + " y " + KILOS_MAXIMOS
			+ " kg.";
	public static final String EN_EL_FUTURO = "La fecha del peso no puede estar en el futuro.";

	private PesoDtos() {
	}

	/** Datos para registrar el peso. Si no viene {@code fecha}, se usa la de hoy. */
	public record NuevoPeso(
			@NotNull(message = FALTA_EL_PESO)
			@DecimalMin(value = KILOS_MINIMOS, message = FUERA_DE_RANGO)
			@DecimalMax(value = KILOS_MAXIMOS, message = FUERA_DE_RANGO)
			Double kilos,

			@PastOrPresent(message = EN_EL_FUTURO)
			LocalDate fecha) {
	}

	public record PesoRespuesta(Long id, double kilos, LocalDate fecha) {
	}
}
