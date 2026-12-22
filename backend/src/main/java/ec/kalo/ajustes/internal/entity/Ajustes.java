package ec.kalo.ajustes.internal.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import ec.kalo.compartido.DatoDeUsuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Los ajustes de la app. Hay uno por usuario (schema.sql lo obliga con UNIQUE). No conoce los DTO: la conversión
 * está en {@code AjustesMapper}.
 */
@Entity
@Table(name = "ajustes")
public class Ajustes extends DatoDeUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Short id;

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

	/** Lo exige JPA; los ajustes nuevos también nacen así y se llenan con los métodos de abajo. */
	public Ajustes() {
	}

	/** La meta diaria y cuándo cambió el registro. Siempre llegan completos: lo que falta queda en {@code null}. */
	public void cambiarMeta(int metaKcalDiaria, LocalDateTime modificadoEn) {
		this.metaKcalDiaria = metaKcalDiaria;
		this.modificadoEn = modificadoEn;
	}

	public void cambiarObjetivos(Integer proteinasGramos, Integer carbohidratosGramos, Integer grasasGramos) {
		this.objetivoProteinasGramos = proteinasGramos;
		this.objetivoCarbohidratosGramos = carbohidratosGramos;
		this.objetivoGrasasGramos = grasasGramos;
	}

	public void cambiarDatosPersonales(Integer estaturaCm, LocalDate fechaNacimiento, String sexo, String nivelActividad,
			String objetivoPeso) {
		this.estaturaCm = estaturaCm;
		this.fechaNacimiento = fechaNacimiento;
		this.sexo = sexo;
		this.nivelActividad = nivelActividad;
		this.objetivoPeso = objetivoPeso;
	}

	public int getMetaKcalDiaria() {
		return metaKcalDiaria;
	}

	public Integer getObjetivoProteinasGramos() {
		return objetivoProteinasGramos;
	}

	public Integer getObjetivoCarbohidratosGramos() {
		return objetivoCarbohidratosGramos;
	}

	public Integer getObjetivoGrasasGramos() {
		return objetivoGrasasGramos;
	}

	public Integer getEstaturaCm() {
		return estaturaCm;
	}

	public LocalDate getFechaNacimiento() {
		return fechaNacimiento;
	}

	public String getSexo() {
		return sexo;
	}

	public String getNivelActividad() {
		return nivelActividad;
	}

	public String getObjetivoPeso() {
		return objetivoPeso;
	}

	public LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	public long getVersion() {
		return version;
	}
}
