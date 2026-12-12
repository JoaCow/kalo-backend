package ec.kalo.peso;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una medición del peso corporal. */
@Entity
@Table(name = "registros_peso")
class RegistroPeso {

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
	RegistroPeso(double kilos, LocalDate fecha) {
		this.uuid = UUID.randomUUID();
		this.kilos = kilos;
		this.fecha = fecha;
		this.modificadoEn = LocalDateTime.now();
	}

	/** Un peso que llega del iPhone. */
	RegistroPeso(PesoSincronizado datos) {
		this.uuid = datos.id();
		actualizarDesde(datos);
	}

	void actualizarDesde(PesoSincronizado datos) {
		this.kilos = datos.kilos();
		this.fecha = datos.fecha();
		this.modificadoEn = datos.modificadoEn();
		this.borrado = datos.borrado();
	}

	void borrar() {
		this.borrado = true;
		this.modificadoEn = LocalDateTime.now();
	}

	PesoSincronizado aSincronizado() {
		return new PesoSincronizado(uuid, kilos, fecha, modificadoEn, borrado);
	}

	Long getId() {
		return id;
	}

	double getKilos() {
		return kilos;
	}

	LocalDate getFecha() {
		return fecha;
	}

	LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	long getVersion() {
		return version;
	}
}
