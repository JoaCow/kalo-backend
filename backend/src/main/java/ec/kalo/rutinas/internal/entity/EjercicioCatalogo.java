package ec.kalo.rutinas.internal.entity;

import java.util.ArrayList;
import java.util.List;

import ec.kalo.compartido.DatoDeUsuario;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

/**
 * Un ejercicio del catálogo del usuario: su nombre se guarda una sola vez y lo comparten los ejercicios de las
 * rutinas y las series. Así el progreso sobrevive aunque se borre la rutina.
 */
@Entity
@Table(name = "ejercicios_catalogo")
public class EjercicioCatalogo extends DatoDeUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Tal como se escribió, para mostrarlo. */
	@Column(nullable = false, length = ReglasRutina.LONGITUD_MAXIMA_NOMBRE)
	private String nombre;

	/** Para encontrarlo sin importar mayúsculas ni espacios ({@link ReglasRutina#normalizar}). */
	@Column(name = "nombre_normalizado", nullable = false)
	private String nombreNormalizado;

	/** Los músculos que trabaja, en {@code ejercicio_musculos}. Son del catálogo, así valen para todas las rutinas. */
	@ElementCollection
	@CollectionTable(name = "ejercicio_musculos", joinColumns = @JoinColumn(name = "catalogo_id"))
	private List<MusculoTrabajado> musculos = new ArrayList<>();

	/** Lo exige JPA. */
	protected EjercicioCatalogo() {
	}

	public EjercicioCatalogo(String nombre) {
		this.nombre = nombre.strip();
		this.nombreNormalizado = ReglasRutina.normalizar(nombre);
	}

	/** Cambia solo la forma de escribirlo (mayúsculas, espacios); el nombre normalizado es el mismo. */
	public void escribirComo(String nombre) {
		this.nombre = nombre.strip();
	}

	/** Reemplaza todos los músculos (los que llegan ya están validados: existen y no se repiten). */
	public void reemplazarMusculos(List<MusculoTrabajado> nuevos) {
		musculos.clear();
		musculos.addAll(nuevos);
	}

	public List<MusculoTrabajado> getMusculos() {
		return musculos;
	}

	public String getNombre() {
		return nombre;
	}
}
