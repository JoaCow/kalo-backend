package ec.kalo.smartfit.internal.repository;

import java.util.HashMap;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SedeRepository {

	private final JdbcTemplate jdbc;

	SedeRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** Código de sede → id. Son pocas (5), así que se leen todas una vez por lote. */
	public Map<String, Long> porCodigo() {
		Map<String, Long> sedes = new HashMap<>();
		jdbc.query("SELECT codigo, id FROM sedes", fila -> {
			sedes.put(fila.getString("codigo"), fila.getLong("id"));
		});
		return sedes;
	}
}
