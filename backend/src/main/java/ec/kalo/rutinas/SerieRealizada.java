package ec.kalo.rutinas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Una serie hecha. Guarda el nombre del ejercicio en vez de una relación con {@link Ejercicio}, para que borrar
 * una rutina no borre el progreso.
 */
@Entity
@Table(name = "series_realizadas")
class SerieRealizada {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** El identificador que comparte con el iPhone. */
	@Column(nullable = false)
	private UUID uuid;

	/** Nombre normalizado, para buscar el historial ({@link ReglasRutina#normalizar}). */
	@Column(nullable = false)
	private String ejercicio;

	/** Nombre tal como se escribió, para devolverlo igual al iPhone. */
	@Column(name = "ejercicio_nombre", nullable = false, length = ReglasRutina.LONGITUD_MAXIMA_NOMBRE)
	private String ejercicioNombre;

	@Column(nullable = false)
	private double kilos;

	@Column(nullable = false)
	private int repeticiones;

	@Column(name = "realizada_en", nullable = false)
	private LocalDateTime realizadaEn;

	@Column(name = "modificado_en", nullable = false)
	private LocalDateTime modificadoEn;

	/** Borrar solo la marca, para que el borrado también llegue al iPhone. */
	@Column(nullable = false)
	private boolean borrado;

	/** La asigna la base en cada cambio (ver schema.sql); Hibernate solo la lee. */
	@Column(nullable = false, insertable = false, updatable = false)
	private long version;

	/** Lo exige JPA. */
	protected SerieRealizada() {
	}

	/** Una serie anotada en esta Mac. */
	SerieRealizada(Ejercicio ejercicio, double kilos, int repeticiones, LocalDateTime realizadaEn) {
		this.uuid = UUID.randomUUID();
		actualizar(ejercicio.getNombre(), kilos, repeticiones, realizadaEn, LocalDateTime.now(), false);
	}

	/** Una serie que llega del iPhone. */
	SerieRealizada(SerieSincronizada datos) {
		this.uuid = datos.id();
		actualizarDesde(datos);
	}

	void actualizarDesde(SerieSincronizada datos) {
		actualizar(datos.ejercicio(), datos.kilos(), datos.repeticiones(), datos.realizadaEn(), datos.modificadoEn(),
				datos.borrado());
	}

	void borrar() {
		this.borrado = true;
		this.modificadoEn = LocalDateTime.now();
	}

	private void actualizar(String nombreEjercicio, double kilos, int repeticiones, LocalDateTime realizadaEn,
			LocalDateTime modificadoEn, boolean borrado) {
		this.ejercicioNombre = nombreEjercicio.strip();
		this.ejercicio = ReglasRutina.normalizar(nombreEjercicio);
		this.kilos = kilos;
		this.repeticiones = repeticiones;
		this.realizadaEn = realizadaEn;
		this.modificadoEn = modificadoEn;
		this.borrado = borrado;
	}

	SerieSincronizada aSincronizada() {
		return new SerieSincronizada(uuid, ejercicioNombre, kilos, repeticiones, realizadaEn, modificadoEn, borrado);
	}

	Long getId() {
		return id;
	}

	double getKilos() {
		return kilos;
	}

	int getRepeticiones() {
		return repeticiones;
	}

	LocalDateTime getRealizadaEn() {
		return realizadaEn;
	}

	LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	long getVersion() {
		return version;
	}

	LocalDate dia() {
		return realizadaEn.toLocalDate();
	}
}
