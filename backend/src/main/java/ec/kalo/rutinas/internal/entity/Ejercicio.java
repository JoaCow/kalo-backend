package ec.kalo.rutinas.internal.entity;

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
public class Ejercicio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** El identificador que comparte con el iPhone. */
	@Column(nullable = false)
	private UUID uuid;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "rutina_id", nullable = false)
	private Rutina rutina;

	/** El nombre está en el catálogo: se guarda una sola vez. */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "catalogo_id", nullable = false)
	private EjercicioCatalogo catalogo;

	@Column(nullable = false)
	private int series;

	@Column(nullable = false)
	private int repeticiones;

	/** Lo exige JPA. */
	protected Ejercicio() {
	}

	public Ejercicio(Rutina rutina, EjercicioCatalogo catalogo, int series, int repeticiones) {
		this(rutina, UUID.randomUUID(), catalogo, series, repeticiones);
	}

	public Ejercicio(Rutina rutina, UUID uuid, EjercicioCatalogo catalogo, int series, int repeticiones) {
		this.rutina = rutina;
		this.uuid = uuid;
		actualizar(catalogo, series, repeticiones);
	}

	public void actualizar(EjercicioCatalogo catalogo, int series, int repeticiones) {
		this.catalogo = catalogo;
		this.series = series;
		this.repeticiones = repeticiones;
	}

	public Long getId() {
		return id;
	}

	public UUID getUuid() {
		return uuid;
	}

	public Rutina getRutina() {
		return rutina;
	}

	public EjercicioCatalogo getCatalogo() {
		return catalogo;
	}

	public String getNombre() {
		return catalogo.getNombre();
	}

	public int getSeries() {
		return series;
	}

	public int getRepeticiones() {
		return repeticiones;
	}
}
