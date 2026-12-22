package ec.kalo.registro.internal.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import ec.kalo.compartido.DatoDeUsuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una comida registrada: qué comiste, cuánto y cuándo. No conoce los DTO: la conversión está en {@code ComidaMapper}. */
@Entity
@Table(name = "comidas")
public class Comida extends DatoDeUsuario {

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

	/** El producto del catálogo propio del que salió; {@code null} si se escribió a mano. */
	@Column(name = "codigo_barras", length = 14)
	private String codigoBarras;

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
	public Comida(String nombre, double kcalPor100Gramos, double gramos, LocalDateTime consumidaEn, String codigoBarras) {
		this(UUID.randomUUID());
		this.codigoBarras = codigoBarras;
		actualizar(nombre, kcalPor100Gramos, gramos, consumidaEn, LocalDateTime.now(), false);
	}

	/** Una comida que llega del iPhone, con su id; el resto lo pone {@link #actualizar}. */
	public Comida(UUID uuid) {
		this.uuid = uuid;
	}

	public void actualizar(String nombre, double kcalPor100Gramos, double gramos, LocalDateTime consumidaEn,
			LocalDateTime modificadoEn, boolean borrado) {
		this.nombre = nombre.strip();
		this.kcalPor100Gramos = kcalPor100Gramos;
		this.gramos = gramos;
		this.consumidaEn = consumidaEn;
		this.modificadoEn = modificadoEn;
		this.borrado = borrado;
	}

	/**
	 * Un cambio hecho en esta Mac ({@code PUT /comidas/{id}}): marca la hora para que viaje en la sincronización.
	 * Los macros no vienen por esa ruta, así que se conservan.
	 */
	public void editar(String nombre, double kcalPor100Gramos, double gramos, LocalDateTime consumidaEn,
			String codigoBarras) {
		actualizar(nombre, kcalPor100Gramos, gramos, consumidaEn, LocalDateTime.now(), false);
		this.codigoBarras = codigoBarras;
	}

	/** El producto del que salió ({@code null} = escrita a mano) y sus macros ({@code null} = desconocidos). */
	public void ponerProductoYMacros(String codigoBarras, Double proteinasPor100Gramos, Double carbohidratosPor100Gramos,
			Double grasasPor100Gramos) {
		this.codigoBarras = codigoBarras;
		this.proteinasPor100Gramos = proteinasPor100Gramos;
		this.carbohidratosPor100Gramos = carbohidratosPor100Gramos;
		this.grasasPor100Gramos = grasasPor100Gramos;
	}

	public void borrar() {
		this.borrado = true;
		this.modificadoEn = LocalDateTime.now();
	}

	public double calorias() {
		return ReglasComida.calorias(kcalPor100Gramos, gramos);
	}

	public Long getId() {
		return id;
	}

	public UUID getUuid() {
		return uuid;
	}

	public String getNombre() {
		return nombre;
	}

	public double getKcalPor100Gramos() {
		return kcalPor100Gramos;
	}

	public Double getProteinasPor100Gramos() {
		return proteinasPor100Gramos;
	}

	public Double getCarbohidratosPor100Gramos() {
		return carbohidratosPor100Gramos;
	}

	public Double getGrasasPor100Gramos() {
		return grasasPor100Gramos;
	}

	public String getCodigoBarras() {
		return codigoBarras;
	}

	public double getGramos() {
		return gramos;
	}

	public LocalDateTime getConsumidaEn() {
		return consumidaEn;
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
