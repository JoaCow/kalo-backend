package ec.kalo.rutinas.internal.entity;

import ec.kalo.compartido.DatoDeUsuario;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

/**
 * Una serie hecha. Apunta al catálogo de ejercicios y no a {@link Ejercicio}, para que borrar una rutina no borre
 * el progreso.
 */
@Entity
@Table(name = "series_realizadas")
public class SerieRealizada extends DatoDeUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** El identificador que comparte con el iPhone. */
	@Column(nullable = false)
	private UUID uuid;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "catalogo_id", nullable = false)
	private EjercicioCatalogo catalogo;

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
	public SerieRealizada(Ejercicio ejercicio, double kilos, int repeticiones, LocalDateTime realizadaEn) {
		this.uuid = UUID.randomUUID();
		actualizar(ejercicio.getCatalogo(), kilos, repeticiones, realizadaEn, LocalDateTime.now(), false);
	}

	/** Una serie que llega del iPhone, con su id; el resto lo pone {@link #actualizar}. */
	public SerieRealizada(UUID uuid) {
		this.uuid = uuid;
	}

	public void borrar() {
		this.borrado = true;
		this.modificadoEn = LocalDateTime.now();
	}

	public void actualizar(EjercicioCatalogo catalogo, double kilos, int repeticiones, LocalDateTime realizadaEn,
			LocalDateTime modificadoEn, boolean borrado) {
		this.catalogo = catalogo;
		this.kilos = kilos;
		this.repeticiones = repeticiones;
		this.realizadaEn = realizadaEn;
		this.modificadoEn = modificadoEn;
		this.borrado = borrado;
	}

	public UUID getUuid() {
		return uuid;
	}

	public EjercicioCatalogo getCatalogo() {
		return catalogo;
	}

	public boolean isBorrado() {
		return borrado;
	}

	public Long getId() {
		return id;
	}

	public double getKilos() {
		return kilos;
	}

	public int getRepeticiones() {
		return repeticiones;
	}

	public LocalDateTime getRealizadaEn() {
		return realizadaEn;
	}

	public LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	public long getVersion() {
		return version;
	}

	public LocalDate dia() {
		return realizadaEn.toLocalDate();
	}
}
