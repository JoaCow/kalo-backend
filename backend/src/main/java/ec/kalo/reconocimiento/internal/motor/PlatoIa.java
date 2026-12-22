package ec.kalo.reconocimiento.internal.motor;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Lo que devuelve un motor de IA, todavía sin revisar: cualquier campo puede faltar o venir fuera de rango.
 * Los puntos ya vienen entre 0 y 1 (cada motor los convierte); {@code ReglasReconocimiento} decide qué se usa.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlatoIa(String plato, List<AlimentoIa> alimentos, Integer puntajeSalud) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record AlimentoIa(String nombre, Double gramos, Double kcal, Double proteinas, Double carbohidratos, Double grasas,
			PuntoIa punto) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record PuntoIa(Double x, Double y) {
	}
}
