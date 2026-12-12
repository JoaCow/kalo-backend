package ec.kalo.peso;

import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

/** Lo que entra y sale por HTTP en el módulo de peso. */
final class PesoDtos {

	/** Límites razonables para una persona adulta; deben coincidir con schema.sql. */
	static final String KILOS_MINIMOS = "20";
	static final String KILOS_MAXIMOS = "400";
	/** Los usa también {@link PesoSincronizado}, para que las dos entradas validen igual. */
	static final String FALTA_EL_PESO = "Falta el peso en kg.";
	static final String FUERA_DE_RANGO = "El peso debe estar entre " + KILOS_MINIMOS + " y " + KILOS_MAXIMOS + " kg.";
	static final String EN_EL_FUTURO = "La fecha del peso no puede estar en el futuro.";

	private PesoDtos() {
	}

	/** Datos para registrar el peso. Si no viene {@code fecha}, se usa la de hoy. */
	record NuevoPeso(
			@NotNull(message = FALTA_EL_PESO)
			@DecimalMin(value = KILOS_MINIMOS, message = FUERA_DE_RANGO)
			@DecimalMax(value = KILOS_MAXIMOS, message = FUERA_DE_RANGO)
			Double kilos,

			@PastOrPresent(message = EN_EL_FUTURO)
			LocalDate fecha) {
	}

	record PesoRespuesta(Long id, double kilos, LocalDate fecha) {

		static PesoRespuesta desde(RegistroPeso registro) {
			return new PesoRespuesta(registro.getId(), registro.getKilos(), registro.getFecha());
		}
	}
}
