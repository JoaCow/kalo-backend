package ec.kalo.ajustes;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Los ajustes de la app. La tabla tiene una sola fila, con id 1 (schema.sql lo obliga). */
@Entity
@Table(name = "ajustes")
class Ajustes {

	static final short ID_UNICO = 1;

	@Id
	private short id;

	@Column(name = "meta_kcal_diaria", nullable = false)
	private int metaKcalDiaria;

	/** Objetivos y datos para calcularlos: {@code null} si no están definidos. */
	@Column(name = "objetivo_proteinas_gramos")
	private Integer objetivoProteinasGramos;

	@Column(name = "objetivo_carbohidratos_gramos")
	private Integer objetivoCarbohidratosGramos;

	@Column(name = "objetivo_grasas_gramos")
	private Integer objetivoGrasasGramos;

	@Column(name = "estatura_cm")
	private Integer estaturaCm;

	@Column(name = "fecha_nacimiento")
	private LocalDate fechaNacimiento;

	private String sexo;

	@Column(name = "nivel_actividad")
	private String nivelActividad;

	@Column(name = "objetivo_peso")
	private String objetivoPeso;

	@Column(name = "modificado_en", nullable = false)
	private LocalDateTime modificadoEn;

	/** La asigna la base en cada cambio (ver schema.sql); Hibernate solo la lee. */
	@Column(nullable = false, insertable = false, updatable = false)
	private long version;

	/** Lo exige JPA. */
	protected Ajustes() {
	}

	Ajustes(AjustesSincronizados datos) {
		this.id = ID_UNICO;
		actualizarDesde(datos);
	}

	void actualizarDesde(AjustesSincronizados datos) {
		this.metaKcalDiaria = datos.metaKcalDiaria();
		this.objetivoProteinasGramos = datos.objetivoProteinasGramos();
		this.objetivoCarbohidratosGramos = datos.objetivoCarbohidratosGramos();
		this.objetivoGrasasGramos = datos.objetivoGrasasGramos();
		this.estaturaCm = datos.estaturaCm();
		this.fechaNacimiento = datos.fechaNacimiento();
		this.sexo = datos.sexo();
		this.nivelActividad = datos.nivelActividad();
		this.objetivoPeso = datos.objetivoPeso();
		this.modificadoEn = datos.modificadoEn();
	}

	AjustesSincronizados aSincronizados() {
		return new AjustesSincronizados(metaKcalDiaria, objetivoProteinasGramos, objetivoCarbohidratosGramos,
				objetivoGrasasGramos, estaturaCm, fechaNacimiento, sexo, nivelActividad, objetivoPeso, modificadoEn);
	}

	LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	long getVersion() {
		return version;
	}
}
