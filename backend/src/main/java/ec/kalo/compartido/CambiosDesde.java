package ec.kalo.compartido;

import java.util.List;

/** Registros cambiados y la versión más alta entre ellos (o la pedida, si no cambió nada). */
public record CambiosDesde<T>(List<T> registros, long versionMaxima) {
}
