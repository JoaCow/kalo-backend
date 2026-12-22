package ec.kalo.rutinas.internal.service;

import java.util.List;

import ec.kalo.compartido.DatosInvalidosException;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.rutinas.EjercicioSincronizado;
import ec.kalo.rutinas.MusculoSincronizado;
import ec.kalo.rutinas.RutinasApi;
import ec.kalo.rutinas.internal.entity.EjercicioCatalogo;
import ec.kalo.rutinas.internal.entity.Musculo;
import ec.kalo.rutinas.internal.entity.MusculoTrabajado;
import ec.kalo.rutinas.internal.entity.ReglasRutina;
import ec.kalo.rutinas.internal.repository.EjercicioCatalogoRepository;
import ec.kalo.rutinas.internal.repository.MusculoRepository;
import org.springframework.stereotype.Component;

/** Busca un ejercicio del catálogo del usuario actual por su nombre, o lo crea si es nuevo. */
@Component
class CatalogoDeEjercicios {

	private final EjercicioCatalogoRepository repositorio;
	private final MusculoRepository musculos;

	CatalogoDeEjercicios(EjercicioCatalogoRepository repositorio, MusculoRepository musculos) {
		this.repositorio = repositorio;
		this.musculos = musculos;
	}

	/** Para las series: se usa el nombre que ya tiene el catálogo. */
	EjercicioCatalogo buscarOCrear(String nombre) {
		return repositorio.findByUsuarioIdAndNombreNormalizado(UsuarioActual.id(), ReglasRutina.normalizar(nombre))
			.orElseGet(() -> repositorio.save(new EjercicioCatalogo(nombre)));
	}

	/**
	 * Para las rutinas, que es donde la persona escribe el nombre: si solo cambió la forma (por ejemplo,
	 * "sentadilla" → "Sentadilla"), el catálogo toma la nueva, para que la rutina vuelva al iPhone tal como se envió.
	 */
	EjercicioCatalogo escritoComo(String nombre) {
		EjercicioCatalogo ejercicio = buscarOCrear(nombre);
		ejercicio.escribirComo(nombre);
		return ejercicio;
	}

	/**
	 * Para un ejercicio de una rutina sincronizada: como {@link #escritoComo}, y además reemplaza sus músculos si la
	 * rutina los trae. Si no los trae (una app anterior), los deja como están.
	 */
	EjercicioCatalogo paraEjercicio(EjercicioSincronizado llegado) {
		return conMusculos(llegado.nombre(), llegado.musculos());
	}

	/**
	 * Como {@link #escritoComo}, y además reemplaza los músculos si vienen ({@code null} = no tocarlos). Un código
	 * que no existe es un 400.
	 */
	EjercicioCatalogo conMusculos(String nombre, List<MusculoSincronizado> nuevos) {
		EjercicioCatalogo ejercicio = escritoComo(nombre);
		if (nuevos != null) {
			ejercicio.reemplazarMusculos(nuevos.stream()
				.map(musculo -> new MusculoTrabajado(buscarMusculo(musculo.musculo()), musculo.rol()))
				.toList());
		}
		return ejercicio;
	}

	private Musculo buscarMusculo(String codigo) {
		return musculos.findByCodigo(codigo)
			.orElseThrow(() -> new DatosInvalidosException(RutinasApi.musculoInexistente(codigo)));
	}
}
