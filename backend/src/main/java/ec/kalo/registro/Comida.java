package ec.kalo.registro;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una comida registrada: qué comiste, cuánto y cuándo. */
@Entity
@Table(name = "comidas")
class Comida {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** El identificador que comparte con el iPhone. */
	@Column(nullable = false)
	private UUID uuid;

	@Column(nullable = false, length = ReglasComida.LONGITUD_MAXIMA_NOMBRE)
	private String nombre;

	@Column(name = "kcal_por_100_gramos", nullable = false)
	private double kcalPor100Gramos;

	/** Macros en g por 100 g; {@code null} si no se conocen. */
	@Column(name = "proteinas_por_100_gramos")
	private Double proteinasPor100Gramos;

	@Column(name = "carbohidratos_por_100_gramos")
	private Double carbohidratosPor100Gramos;

	@Column(name = "grasas_por_100_gramos")
	private Double grasasPor100Gramos;

	@Column(nullable = false)
	private double gramos;

	@Column(name = "consumida_en", nullable = false)
	private LocalDateTime consumidaEn;

	@Column(name = "modificado_en", nullable = false)
	private LocalDateTime modificadoEn;

	/** Borrar solo la marca, para que el borrado también llegue al iPhone. */
	@Column(nullable = false)
	private boolean borrado;

	/** La asigna la base en cada cambio (ver schema.sql); Hibernate solo la lee. */
	@Column(nullable = false, insertable = false, updatable = false)
	private long version;

	/** Lo exige JPA. */
	protected Comida() {
	}

	/** Una comida nueva registrada en esta Mac. */
	Comida(String nombre, double kcalPor100Gramos, double gramos, LocalDateTime consumidaEn) {
		this.uuid = UUID.randomUUID();
		actualizar(nombre, kcalPor100Gramos, gramos, consumidaEn, LocalDateTime.now(), false);
	}

	/** Una comida que llega del iPhone. */
	Comida(ComidaSincronizada datos) {
		this.uuid = datos.id();
		actualizarDesde(datos);
	}

	void actualizarDesde(ComidaSincronizada datos) {
		actualizar(datos.nombre(), datos.kcalPor100Gramos(), datos.gramos(), datos.consumidaEn(), datos.modificadoEn(),
				datos.borrado());
		this.proteinasPor100Gramos = datos.proteinasPor100Gramos();
		this.carbohidratosPor100Gramos = datos.carbohidratosPor100Gramos();
		this.grasasPor100Gramos = datos.grasasPor100Gramos();
	}

	void borrar() {
		this.borrado = true;
		this.modificadoEn = LocalDateTime.now();
	}

	private void actualizar(String nombre, double kcalPor100Gramos, double gramos, LocalDateTime consumidaEn,
			LocalDateTime modificadoEn, boolean borrado) {
		this.nombre = nombre.strip();
		this.kcalPor100Gramos = kcalPor100Gramos;
		this.gramos = gramos;
		this.consumidaEn = consumidaEn;
		this.modificadoEn = modificadoEn;
		this.borrado = borrado;
	}

	ComidaSincronizada aSincronizada() {
		return new ComidaSincronizada(uuid, nombre, kcalPor100Gramos, proteinasPor100Gramos,
				carbohidratosPor100Gramos, grasasPor100Gramos, gramos, consumidaEn, modificadoEn, borrado);
	}

	double calorias() {
		return ReglasComida.calorias(kcalPor100Gramos, gramos);
	}

	Long getId() {
		return id;
	}

	String getNombre() {
		return nombre;
	}

	double getKcalPor100Gramos() {
		return kcalPor100Gramos;
	}

	double getGramos() {
		return gramos;
	}

	LocalDateTime getConsumidaEn() {
		return consumidaEn;
	}

	LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	long getVersion() {
		return version;
	}
}
