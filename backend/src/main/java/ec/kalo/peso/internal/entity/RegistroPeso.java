package ec.kalo.peso.internal.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import ec.kalo.compartido.DatoDeUsuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una medición del peso corporal. No conoce los DTO: la conversión está en {@code PesoMapper}. */
@Entity
@Table(name = "registros_peso")
public class RegistroPeso extends DatoDeUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** El identificador que comparte con el iPhone. */
	@Column(nullable = false)
	private UUID uuid;

	@Column(nullable = false)
	private double kilos;

	@Column(nullable = false)
	private LocalDate fecha;

	@Column(name = "modificado_en", nullable = false)
	private LocalDateTime modificadoEn;

	/** Borrar solo la marca, para que el borrado también llegue al iPhone. */
	@Column(nullable = false)
	private boolean borrado;

	/** La asigna la base en cada cambio (ver schema.sql); Hibernate solo la lee. */
	@Column(nullable = false, insertable = false, updatable = false)
	private long version;

	/** Lo exige JPA. */
	protected RegistroPeso() {
	}

	/** Un peso nuevo registrado en esta Mac. */
	public RegistroPeso(double kilos, LocalDate fecha) {
		this(UUID.randomUUID(), kilos, fecha, LocalDateTime.now(), false);
	}

	/** Un peso que llega del iPhone, con su id. */
	public RegistroPeso(UUID uuid, double kilos, LocalDate fecha, LocalDateTime modificadoEn, boolean borrado) {
		this.uuid = uuid;
		actualizar(kilos, fecha, modificadoEn, borrado);
	}

	public void actualizar(double kilos, LocalDate fecha, LocalDateTime modificadoEn, boolean borrado) {
		this.kilos = kilos;
		this.fecha = fecha;
		this.modificadoEn = modificadoEn;
		this.borrado = borrado;
	}

	/** Un cambio hecho en esta Mac ({@code PUT /pesos/{id}}): marca la hora para que viaje en la sincronización. */
	public void editar(double kilos, LocalDate fecha) {
		actualizar(kilos, fecha, LocalDateTime.now(), false);
	}

	public void borrar() {
		this.borrado = true;
		this.modificadoEn = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public UUID getUuid() {
		return uuid;
	}

	public double getKilos() {
		return kilos;
	}

	public LocalDate getFecha() {
		return fecha;
	}

	public LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	public boolean isBorrado() {
		return borrado;
	}

	public long getVersion() {
		return version;
	}
}
