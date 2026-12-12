package ec.kalo.compartido;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Las versiones las asigna la base (función {@code kalo_asignar_version()} de schema.sql), que toma este mismo
 * bloqueo antes de cada cambio y lo suelta al confirmar. Así los cambios se confirman en el orden de sus versiones
 * y la sincronización, que también lo toma, nunca ve la versión 11 confirmada mientras la 10 sigue en curso.
 */
@Component
public class BloqueoDeVersiones {

	/** Debe coincidir con el número que usa {@code kalo_asignar_version()} en schema.sql. */
	static final long CLAVE = 2026121101L;

	private final JdbcTemplate jdbc;

	BloqueoDeVersiones(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** Espera a que terminen los cambios en curso; el bloqueo dura hasta el fin de la transacción. */
	@Transactional(propagation = Propagation.MANDATORY)
	public void bloquear() {
		jdbc.execute("select pg_advisory_xact_lock(" + CLAVE + ")");
	}
}
