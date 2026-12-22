package ec.kalo.rutinas.internal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Una fila de {@code ejercicio_musculos}: un músculo que trabaja un ejercicio del catálogo, y si es principal. */
@Embeddable
public class MusculoTrabajado {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "musculo_id", nullable = false)
	private Musculo musculo;

	@Column(nullable = false, length = 12)
	private String rol;

	/** Lo exige JPA. */
	protected MusculoTrabajado() {
	}

	public MusculoTrabajado(Musculo musculo, String rol) {
		this.musculo = musculo;
		this.rol = rol;
	}

	public Musculo getMusculo() {
		return musculo;
	}

	public String getRol() {
		return rol;
	}
}
