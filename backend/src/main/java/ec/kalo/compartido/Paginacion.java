package ec.kalo.compartido;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;

/**
 * Paginación en el servidor para los listados: {@code ?pagina=0&tamano=20}. La respuesta es la lista de la página
 * y el total de elementos va en la cabecera {@value #CABECERA_TOTAL}.
 */
public final class Paginacion {

	public static final int TAMANO_POR_DEFECTO = 20;
	public static final int TAMANO_MAXIMO = 100;
	public static final String CABECERA_TOTAL = "X-Total-Count";
	static final String PAGINA_NEGATIVA = "La página debe ser 0 o mayor.";
	static final String TAMANO_FUERA_DE_RANGO = "El tamaño de página debe estar entre 1 y " + TAMANO_MAXIMO + ".";

	private Paginacion() {
	}

	/** Si se pide paginar: basta con que venga {@code pagina} o {@code tamano}. */
	public static boolean pedida(Integer pagina, Integer tamano) {
		return pagina != null || tamano != null;
	}

	/** La página pedida (por defecto, la 0 de 20 elementos), con su orden. 400 si se sale de los límites. */
	public static Pageable pedir(Integer pagina, Integer tamano, Sort orden) {
		int numero = pagina != null ? pagina : 0;
		int elementos = tamano != null ? tamano : TAMANO_POR_DEFECTO;
		if (numero < 0) {
			throw new DatosInvalidosException(PAGINA_NEGATIVA);
		}
		if (elementos < 1 || elementos > TAMANO_MAXIMO) {
			throw new DatosInvalidosException(TAMANO_FUERA_DE_RANGO);
		}
		return PageRequest.of(numero, elementos, orden);
	}

	/** 200 con los elementos de la página y el total en {@value #CABECERA_TOTAL}. */
	public static <T> ResponseEntity<List<T>> respuesta(Page<T> pagina) {
		return ResponseEntity.ok()
			.header(CABECERA_TOTAL, String.valueOf(pagina.getTotalElements()))
			.body(pagina.getContent());
	}
}
