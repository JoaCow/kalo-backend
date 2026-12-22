package ec.kalo.smartfit;

import java.time.LocalDateTime;

/** El estado y los totales de una carga de socios. Es parte de la API del módulo. */
public record ResumenDeCarga(long id, String sistemaOrigen, String enviadoPor, LocalDateTime inicio, LocalDateTime fin,
		String estado, int total, int insertadas, int duplicadas, int rechazadas) {
}
