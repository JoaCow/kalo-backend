package ec.kalo.rutinas.internal.mapper;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import ec.kalo.rutinas.EjercicioSincronizado;
import ec.kalo.rutinas.MusculoSincronizado;
import ec.kalo.rutinas.RutinaSincronizada;
import ec.kalo.rutinas.SerieSincronizada;
import ec.kalo.rutinas.internal.dto.RutinasDtos.DiaRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.EjercicioRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.MusculoRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.RutinaRespuesta;
import ec.kalo.rutinas.internal.dto.RutinasDtos.SerieRespuesta;
import ec.kalo.rutinas.internal.entity.Ejercicio;
import ec.kalo.rutinas.internal.entity.EjercicioCatalogo;
import ec.kalo.rutinas.internal.entity.Musculo;
import ec.kalo.rutinas.internal.entity.Rutina;
import ec.kalo.rutinas.internal.entity.Rutina.DatosEjercicio;
import ec.kalo.rutinas.internal.entity.SerieRealizada;

/** Convierte entre las entidades de rutinas (rutina, ejercicio, serie, músculo) y los DTO del módulo. */
public final class RutinaMapper {

	private RutinaMapper() {
	}

	// ---------- rutinas ----------

	/** {@code catalogo} da la entrada del catálogo de cada ejercicio (y le pone sus músculos, si llegan). */
	public static Rutina nueva(RutinaSincronizada datos, Function<EjercicioSincronizado, EjercicioCatalogo> catalogo) {
		Rutina rutina = new Rutina(datos.id());
		actualizar(rutina, datos, catalogo);
		return rutina;
	}

	public static void actualizar(Rutina rutina, RutinaSincronizada datos,
			Function<EjercicioSincronizado, EjercicioCatalogo> catalogo) {
		rutina.actualizar(datos.nombre(), datos.modificadoEn(), datos.borrado(), datosEjercicios(datos, catalogo));
	}

	/**
	 * Si dos ejercicios llegan con el mismo id, vale el último; solo de esos se busca su entrada del catálogo. El
	 * orden es el del {@code HashMap}, como antes de separar el mapper: así los ejercicios nuevos reciben sus ids en
	 * el mismo orden de siempre.
	 */
	private static List<DatosEjercicio> datosEjercicios(RutinaSincronizada datos,
			Function<EjercicioSincronizado, EjercicioCatalogo> catalogo) {
		Map<UUID, EjercicioSincronizado> unoPorId = datos.ejercicios().stream()
			.collect(Collectors.toMap(EjercicioSincronizado::id, Function.identity(), (primero, segundo) -> segundo));
		return unoPorId.values().stream()
			.map(llegado -> new DatosEjercicio(llegado.id(), catalogo.apply(llegado), llegado.series(),
					llegado.repeticiones()))
			.toList();
	}

	public static RutinaSincronizada aSincronizada(Rutina rutina) {
		return new RutinaSincronizada(rutina.getUuid(), rutina.getNombre(),
				rutina.getEjercicios().stream().map(RutinaMapper::aSincronizado).toList(), rutina.getModificadoEn(),
				rutina.isBorrado());
	}

	public static RutinaRespuesta aRespuesta(Rutina rutina) {
		return new RutinaRespuesta(rutina.getId(), rutina.getNombre(),
				rutina.getEjercicios().stream().map(RutinaMapper::aRespuesta).toList());
	}

	// ---------- ejercicios y sus músculos ----------

	public static EjercicioSincronizado aSincronizado(Ejercicio ejercicio) {
		return new EjercicioSincronizado(ejercicio.getUuid(), ejercicio.getNombre(), ejercicio.getSeries(),
				ejercicio.getRepeticiones(), musculos(ejercicio.getCatalogo()));
	}

	public static EjercicioRespuesta aRespuesta(Ejercicio ejercicio) {
		return new EjercicioRespuesta(ejercicio.getId(), ejercicio.getNombre(), ejercicio.getSeries(),
				ejercicio.getRepeticiones(), musculos(ejercicio.getCatalogo()));
	}

	/** Primero los principales; dentro de cada grupo, por código, para que el orden no dependa de la base. */
	public static List<MusculoSincronizado> musculos(EjercicioCatalogo catalogo) {
		return catalogo.getMusculos().stream()
			.map(trabajado -> new MusculoSincronizado(trabajado.getMusculo().getCodigo(), trabajado.getRol()))
			.sorted(Comparator.comparing((MusculoSincronizado musculo) -> !musculo.esPrincipal())
				.thenComparing(MusculoSincronizado::musculo))
			.toList();
	}

	public static MusculoRespuesta aRespuesta(Musculo musculo) {
		return new MusculoRespuesta(musculo.getCodigo(), musculo.getNombre(), musculo.getVista());
	}

	// ---------- series ----------

	public static SerieRealizada nueva(SerieSincronizada datos, EjercicioCatalogo catalogo) {
		SerieRealizada serie = new SerieRealizada(datos.id());
		actualizar(serie, datos, catalogo);
		return serie;
	}

	public static void actualizar(SerieRealizada serie, SerieSincronizada datos, EjercicioCatalogo catalogo) {
		serie.actualizar(catalogo, datos.kilos(), datos.repeticiones(), datos.realizadaEn(), datos.modificadoEn(),
				datos.borrado());
	}

	public static SerieSincronizada aSincronizada(SerieRealizada serie) {
		return new SerieSincronizada(serie.getUuid(), serie.getCatalogo().getNombre(), serie.getKilos(),
				serie.getRepeticiones(), serie.getRealizadaEn(), serie.getModificadoEn(), serie.isBorrado());
	}

	public static SerieRespuesta aRespuesta(SerieRealizada serie) {
		return new SerieRespuesta(serie.getId(), serie.getKilos(), serie.getRepeticiones(), serie.getRealizadaEn());
	}

	public static DiaRespuesta aDia(LocalDate fecha, double mejorKilos, List<SerieRealizada> series) {
		return new DiaRespuesta(fecha, mejorKilos, series.stream().map(RutinaMapper::aRespuesta).toList());
	}
}
