package ec.kalo.alimentos;

import java.time.LocalDateTime;

import ec.kalo.compartido.LimitesAlimento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un producto del catálogo propio: los que se guardan a mano porque no están en Open Food Facts. */
@Entity
@Table(name = "productos_propios")
class ProductoPropio {

	/** El código de barras es la clave: guardar otra vez el mismo código reemplaza el producto. */
	@Id
	@Column(name = "codigo_barras", length = 14)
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
	ProductoPropio(String codigoBarras, String nombre, double kcalPor100Gramos, Double cantidadEnvase) {
		this(codigoBarras, nombre, kcalPor100Gramos, cantidadEnvase, LocalDateTime.now());
	}

	/** Un producto que llega del iPhone. */
	ProductoPropio(ProductoSincronizado datos) {
		this(datos.codigoBarras(), datos.nombre(), datos.kcalPor100Gramos(), datos.cantidadEnvase(),
				datos.modificadoEn());
		this.proteinasPor100Gramos = datos.proteinasPor100Gramos();
		this.carbohidratosPor100Gramos = datos.carbohidratosPor100Gramos();
		this.grasasPor100Gramos = datos.grasasPor100Gramos();
		this.porcionGramos = datos.porcionGramos();
	}

	private ProductoPropio(String codigoBarras, String nombre, double kcalPor100Gramos, Double cantidadEnvase,
			LocalDateTime modificadoEn) {
		this.codigoBarras = codigoBarras;
		this.nombre = nombre.strip();
		this.kcalPor100Gramos = kcalPor100Gramos;
		this.cantidadEnvase = cantidadEnvase;
		this.modificadoEn = modificadoEn;
	}

	Producto aProducto() {
		return new Producto(codigoBarras, nombre, kcalPor100Gramos, proteinasPor100Gramos, carbohidratosPor100Gramos,
				grasasPor100Gramos, cantidadEnvase);
	}

	ProductoSincronizado aSincronizado() {
		return new ProductoSincronizado(codigoBarras, nombre, kcalPor100Gramos, proteinasPor100Gramos,
				carbohidratosPor100Gramos, grasasPor100Gramos, cantidadEnvase, porcionGramos, modificadoEn);
	}

	String getCodigoBarras() {
		return codigoBarras;
	}

	LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	long getVersion() {
		return version;
	}
}
