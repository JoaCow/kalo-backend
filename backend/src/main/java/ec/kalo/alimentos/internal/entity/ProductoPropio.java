package ec.kalo.alimentos.internal.entity;

import java.time.LocalDateTime;

import ec.kalo.compartido.DatoDeUsuario;
import ec.kalo.compartido.LimitesAlimento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Un producto del catálogo propio: los que se guardan a mano porque no están en Open Food Facts. No conoce los
 * DTO: la conversión está en {@code ProductoMapper}.
 */
@Entity
@Table(name = "productos_propios")
public class ProductoPropio extends DatoDeUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Único por usuario: guardar otra vez el mismo código reemplaza el producto de ese usuario. */
	@Column(name = "codigo_barras", nullable = false, length = 14)
	private String codigoBarras;

	@Column(nullable = false, length = LimitesAlimento.LONGITUD_MAXIMA_NOMBRE)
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

	/** En g o ml; {@code null} si no se conoce. */
	@Column(name = "cantidad_envase")
	private Double cantidadEnvase;

	/** Una porción según la etiqueta, en g o ml; {@code null} si no se conoce. */
	@Column(name = "porcion_gramos")
	private Double porcionGramos;

	@Column(name = "modificado_en", nullable = false)
	private LocalDateTime modificadoEn;

	/** La asigna la base en cada cambio (ver schema.sql); Hibernate solo la lee. */
	@Column(nullable = false, insertable = false, updatable = false)
	private long version;

	/** Lo exige JPA. */
	protected ProductoPropio() {
	}

	/** Un producto guardado en esta Mac por {@code PUT /alimentos}, que no trae macros ni porción. */
	public ProductoPropio(String codigoBarras, String nombre, double kcalPor100Gramos, Double cantidadEnvase) {
		this(codigoBarras, nombre, kcalPor100Gramos, cantidadEnvase, LocalDateTime.now());
	}

	/** Un producto con su fecha de modificación (el que llega del iPhone); los macros y la porción van aparte. */
	public ProductoPropio(String codigoBarras, String nombre, double kcalPor100Gramos, Double cantidadEnvase,
			LocalDateTime modificadoEn) {
		this.codigoBarras = codigoBarras;
		reemplazar(nombre, kcalPor100Gramos, cantidadEnvase, modificadoEn);
	}

	/** Reemplaza los datos del producto (los macros y la porción van aparte, con {@link #ponerMacrosYPorcion}). */
	public void reemplazar(String nombre, double kcalPor100Gramos, Double cantidadEnvase, LocalDateTime modificadoEn) {
		this.nombre = nombre.strip();
		this.kcalPor100Gramos = kcalPor100Gramos;
		this.cantidadEnvase = cantidadEnvase;
		this.modificadoEn = modificadoEn;
	}

	/** Macros en g por 100 g y porción en g o ml; {@code null} = desconocido. */
	public void ponerMacrosYPorcion(Double proteinasPor100Gramos, Double carbohidratosPor100Gramos,
			Double grasasPor100Gramos, Double porcionGramos) {
		this.proteinasPor100Gramos = proteinasPor100Gramos;
		this.carbohidratosPor100Gramos = carbohidratosPor100Gramos;
		this.grasasPor100Gramos = grasasPor100Gramos;
		this.porcionGramos = porcionGramos;
	}

	public Long getId() {
		return id;
	}

	public String getCodigoBarras() {
		return codigoBarras;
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

	public Double getCantidadEnvase() {
		return cantidadEnvase;
	}

	public Double getPorcionGramos() {
		return porcionGramos;
	}

	public LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	public long getVersion() {
		return version;
	}
}
