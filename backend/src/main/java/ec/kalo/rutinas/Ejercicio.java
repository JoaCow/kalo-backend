package ec.kalo.rutinas;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Un ejercicio de una rutina, con su objetivo: cuántas series y de cuántas repeticiones. */
@Entity
@Table(name = "ejercicios")
class Ejercicio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** El identificador que comparte con el iPhone. */
	@Column(nullable = false)
	private UUID uuid;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "rutina_id", nullable = false)
	private Rutina rutina;

	@Column(nullable = false, length = ReglasRutina.LONGITUD_MAXIMA_NOMBRE)
	private String nombre;

	@Column(nullable = false)
	private int series;

	@Column(nullable = false)
	private int repeticiones;

	/** Lo exige JPA. */
	protected Ejercicio() {
	}

	Ejercicio(Rutina rutina, String nombre, int series, int repeticiones) {
		this(rutina, UUID.randomUUID(), nombre, series, repeticiones);
	}

	Ejercicio(Rutina rutina, UUID uuid, String nombre, int series, int repeticiones) {
		this.rutina = rutina;
		this.uuid = uuid;
		actualizar(nombre, series, repeticiones);
	}

	void actualizar(String nombre, int series, int repeticiones) {
		this.nombre = nombre.strip();
		this.series = series;
		this.repeticiones = repeticiones;
	}

	EjercicioSincronizado aSincronizado() {
		return new EjercicioSincronizado(uuid, nombre, series, repeticiones);
	}

	Long getId() {
		return id;
	}

	UUID getUuid() {
		return uuid;
	}

	Rutina getRutina() {
		return rutina;
	}

	String getNombre() {
		return nombre;
	}

	int getSeries() {
		return series;
	}

	int getRepeticiones() {
		return repeticiones;
	}
}
