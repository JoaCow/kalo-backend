package ec.kalo.rutinas;

import java.util.List;
import java.util.Set;

import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.ReglasDeSincronizacion;

/**
 * La única puerta del módulo de rutinas para los demás módulos: entra y sale solo por aquí, con
 * {@link RutinaSincronizada}, {@link EjercicioSincronizado}, {@link MusculoSincronizado} y {@link SerieSincronizada}.
 * La sincronización sigue las {@link ReglasDeSincronizacion}.
 */
public interface RutinasApi {

	/** Guarda las rutinas que llegan del iPhone: cada una viaja completa y sus ejercicios reemplazan a los anteriores. */
	void aplicarRutinas(List<RutinaSincronizada> rutinas);

	CambiosDesde<RutinaSincronizada> rutinasDesde(long version);

	/** Guarda las series que llegan del iPhone; van por nombre de ejercicio. */
	void aplicarSeries(List<SerieSincronizada> series);

	CambiosDesde<SerieSincronizada> seriesDesde(long version);

	/** Los códigos del catálogo de músculos, por ejemplo "pecho" o "cuadriceps". */
	Set<String> codigosDeMusculos();

	/** El mensaje de error cuando un ejercicio nombra un músculo que no está en el catálogo. */
	static String musculoInexistente(String codigo) {
		return "El músculo «" + codigo + "» no existe.";
	}
}
