package ec.kalo.rutinas.internal.entity;

import ec.kalo.compartido.DatoDeUsuario;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

/** Una rutina de entrenamiento. Sus ejercicios se guardan con ella. No conoce los DTO: la conversión está en {@code RutinaMapper}. */
@Entity
@Table(name = "rutinas")
public class Rutina extends DatoDeUsuario {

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
	public Rutina(String nombre) {
		this.uuid = UUID.randomUUID();
		this.nombre = nombre.strip();
		this.modificadoEn = LocalDateTime.now();
	}

	/** Una rutina que llega del iPhone, con su id; el resto lo pone {@link #actualizar}. */
	public Rutina(UUID uuid) {
		this.uuid = uuid;
	}

	/** Un ejercicio tal como llega, con su entrada del catálogo ya resuelta. */
	public record DatosEjercicio(UUID uuid, EjercicioCatalogo catalogo, int series, int repeticiones) {
	}

	public void agregarEjercicio(EjercicioCatalogo catalogo, int series, int repeticiones) {
		ejercicios.add(new Ejercicio(this, catalogo, series, repeticiones));
	}

	/**
	 * Los ejercicios que llegan reemplazan a los anteriores. Los que conservan su id se actualizan en vez de
	 * borrarse y crearse otra vez, así mantienen su id numérico en las rutas anteriores. {@code ejercicios} no repite
	 * ids, y los nuevos se agregan en ese orden.
	 */
	public void actualizar(String nombre, LocalDateTime modificadoEn, boolean borrado, List<DatosEjercicio> ejercicios) {
		this.nombre = nombre.strip();
		this.modificadoEn = modificadoEn;
		this.borrado = borrado;
		Set<UUID> llegan = ejercicios.stream().map(DatosEjercicio::uuid).collect(Collectors.toSet());
		this.ejercicios.removeIf(ejercicio -> !llegan.contains(ejercicio.getUuid()));
		Map<UUID, Ejercicio> actuales = this.ejercicios.stream()
			.collect(Collectors.toMap(Ejercicio::getUuid, Function.identity()));
		for (DatosEjercicio llegado : ejercicios) {
			Ejercicio actual = actuales.get(llegado.uuid());
			if (actual != null) {
				actual.actualizar(llegado.catalogo(), llegado.series(), llegado.repeticiones());
			}
			else {
				this.ejercicios.add(new Ejercicio(this, llegado.uuid(), llegado.catalogo(), llegado.series(),
						llegado.repeticiones()));
			}
		}
	}

	public void borrar() {
		this.borrado = true;
		this.modificadoEn = LocalDateTime.now();
	}

	public UUID getUuid() {
		return uuid;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public List<Ejercicio> getEjercicios() {
		return ejercicios;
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
