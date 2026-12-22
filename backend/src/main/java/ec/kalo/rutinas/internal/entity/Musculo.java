package ec.kalo.rutinas.internal.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Un músculo del catálogo fijo que llena schema.sql. La API nunca lo cambia: solo lo lee. */
@Entity
@Table(name = "musculos")
public class Musculo {

	@Id
	private Long id;

	/** Lo que viaja por la API, por ejemplo "cuadriceps". */
	@Column(nullable = false, unique = true, length = 30)
	private String codigo;

	@Column(nullable = false, length = 50)
	private String nombre;

	/** "frente" o "espalda": en qué lado del mapa muscular se dibuja. */
	@Column(nullable = false, length = 10)
	private String vista;

	/** Lo exige JPA. */
	protected Musculo() {
	}

	public String getCodigo() {
		return codigo;
	}

	public String getNombre() {
		return nombre;
	}

	public String getVista() {
		return vista;
	}
}
