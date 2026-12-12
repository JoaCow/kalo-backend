package ec.kalo.rutinas;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Una rutina de entrenamiento. Sus ejercicios se guardan con ella. */
@Entity
@Table(name = "rutinas")
class Rutina {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** El identificador que comparte con el iPhone. */
	@Column(nullable = false)
	private UUID uuid;

	@Column(nullable = false, length = ReglasRutina.LONGITUD_MAXIMA_NOMBRE)
	private String nombre;

	@OneToMany(mappedBy = "rutina", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<Ejercicio> ejercicios = new ArrayList<>();

	@Column(name = "modificado_en", nullable = false)
	private LocalDateTime modificadoEn;

	/** Borrar solo la marca, para que el borrado también llegue al iPhone. */
	@Column(nullable = false)
	private boolean borrado;

	/** La asigna la base en cada cambio (ver schema.sql); Hibernate solo la lee. */
	@Column(nullable = false, insertable = false, updatable = false)
	private long version;

	/** Lo exige JPA. */
	protected Rutina() {
	}

	/** Una rutina nueva creada en esta Mac. */
	Rutina(String nombre) {
		this.uuid = UUID.randomUUID();
		this.nombre = nombre.strip();
		this.modificadoEn = LocalDateTime.now();
	}

	/** Una rutina que llega del iPhone. */
	Rutina(RutinaSincronizada datos) {
		this.uuid = datos.id();
		actualizarDesde(datos);
	}

	void agregarEjercicio(String nombre, int series, int repeticiones) {
		ejercicios.add(new Ejercicio(this, UUID.randomUUID(), nombre, series, repeticiones));
	}

	/**
	 * Los ejercicios que llegan reemplazan a los anteriores. Los que conservan su id se actualizan en vez de
	 * borrarse y crearse otra vez, así mantienen su id numérico en las rutas anteriores.
	 */
	void actualizarDesde(RutinaSincronizada datos) {
		this.nombre = datos.nombre().strip();
		this.modificadoEn = datos.modificadoEn();
		this.borrado = datos.borrado();
		Map<UUID, EjercicioSincronizado> llegados = datos.ejercicios().stream()
			.collect(Collectors.toMap(EjercicioSincronizado::id, Function.identity(), (primero, segundo) -> segundo));
		ejercicios.removeIf(ejercicio -> !llegados.containsKey(ejercicio.getUuid()));
		Map<UUID, Ejercicio> actuales = ejercicios.stream()
			.collect(Collectors.toMap(Ejercicio::getUuid, Function.identity()));
		for (EjercicioSincronizado llegado : llegados.values()) {
			Ejercicio actual = actuales.get(llegado.id());
			if (actual != null) {
				actual.actualizar(llegado.nombre(), llegado.series(), llegado.repeticiones());
			}
			else {
				ejercicios.add(new Ejercicio(this, llegado.id(), llegado.nombre(), llegado.series(), llegado.repeticiones()));
			}
		}
	}

	void borrar() {
		this.borrado = true;
		this.modificadoEn = LocalDateTime.now();
	}

	RutinaSincronizada aSincronizada() {
		return new RutinaSincronizada(uuid, nombre, ejercicios.stream().map(Ejercicio::aSincronizado).toList(),
				modificadoEn, borrado);
	}

	Long getId() {
		return id;
	}

	String getNombre() {
		return nombre;
	}

	List<Ejercicio> getEjercicios() {
		return ejercicios;
	}

	LocalDateTime getModificadoEn() {
		return modificadoEn;
	}

	boolean isBorrado() {
		return borrado;
	}

	long getVersion() {
		return version;
	}
}
