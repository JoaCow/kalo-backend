package ec.kalo.smartfit.internal.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import ec.kalo.smartfit.ResumenDeCarga;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ErrorDeFila;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** Las cargas y sus errores, con JDBC directo. */
@Repository
public class CargaRepository {

	public static final String EN_CURSO = "en_curso";
	public static final String TERMINADA = "terminada";

	private static final RowMapper<ResumenDeCarga> CARGA = (fila, numero) -> new ResumenDeCarga(fila.getLong("id"),
			fila.getString("sistema_origen"), fila.getString("enviado_por"), fecha(fila.getTimestamp("inicio")),
			fecha(fila.getTimestamp("fin")), fila.getString("estado"), fila.getInt("total"), fila.getInt("insertadas"),
			fila.getInt("duplicadas"), fila.getInt("rechazadas"));
	private static final RowMapper<ErrorDeFila> ERROR = (fila, numero) -> new ErrorDeFila(fila.getInt("linea"),
			fila.getString("motivo"));

	private final JdbcTemplate jdbc;

	CargaRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	public long crear(String sistemaOrigen, String enviadoPor) {
		return jdbc.queryForObject("INSERT INTO cargas (sistema_origen, enviado_por, inicio, estado) "
				+ "VALUES (?, ?, LOCALTIMESTAMP, ?) RETURNING id", Long.class, sistemaOrigen, enviadoPor, EN_CURSO);
	}

	public Optional<ResumenDeCarga> buscar(long id) {
		return jdbc.query("SELECT * FROM cargas WHERE id = ?", CARGA, id).stream().findFirst();
	}

	/** Suma los totales de un lote en una sola sentencia, así dos lotes a la vez no se pisan. */
	public void sumar(long id, int total, int insertadas, int duplicadas, int rechazadas, boolean ultimo) {
		jdbc.update("UPDATE cargas SET total = total + ?, insertadas = insertadas + ?, duplicadas = duplicadas + ?, "
				+ "rechazadas = rechazadas + ?, fin = LOCALTIMESTAMP, estado = ? WHERE id = ?", total, insertadas,
				duplicadas, rechazadas, ultimo ? TERMINADA : EN_CURSO, id);
	}

	public void registrarErrores(long cargaId, List<ErrorDeFila> errores) {
		if (!errores.isEmpty()) {
			jdbc.batchUpdate("INSERT INTO carga_errores (carga_id, linea, motivo) VALUES (?, ?, ?)", errores,
					errores.size(), (sentencia, error) -> {
						sentencia.setLong(1, cargaId);
						sentencia.setInt(2, error.linea());
						sentencia.setString(3, error.motivo());
					});
		}
	}

	public List<ErrorDeFila> errores(long cargaId, int cantidad, long desde) {
		return jdbc.query("SELECT linea, motivo FROM carga_errores WHERE carga_id = ? ORDER BY linea, id LIMIT ? OFFSET ?",
				ERROR, cargaId, cantidad, desde);
	}

	public long contarErrores(long cargaId) {
		return jdbc.queryForObject("SELECT count(*) FROM carga_errores WHERE carga_id = ?", Long.class, cargaId);
	}

	/** De la más reciente a la más antigua. */
	public List<ResumenDeCarga> listar(int cantidad, long desde) {
		return jdbc.query("SELECT * FROM cargas ORDER BY id DESC LIMIT ? OFFSET ?", CARGA, cantidad, desde);
	}

	public long contar() {
		return jdbc.queryForObject("SELECT count(*) FROM cargas", Long.class);
	}

	private static LocalDateTime fecha(Timestamp momento) {
		return momento == null ? null : momento.toLocalDateTime();
	}
}
