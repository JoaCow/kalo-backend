package ec.kalo.smartfit.internal.repository;

import java.sql.Date;
import java.util.List;
import java.util.Locale;

import ec.kalo.smartfit.internal.dto.SmartfitDtos.SocioRespuesta;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.SocioValido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/** Socios con JDBC directo: la carga masiva inserta por lotes y no necesita entidades. */
@Repository
public class SocioRepository {

	/** Un duplicado (misma cédula o mismo correo) no detiene el lote: esa fila simplemente no se inserta. */
	private static final String INSERTAR = """
			INSERT INTO socios (cedula, nombre, correo, fecha_nacimiento, sexo, estatura_cm, peso_kg, plan, sede_id, carga_id)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			ON CONFLICT DO NOTHING""";
	private static final String COLUMNAS = """
			s.id, s.cedula, s.nombre, s.correo, s.fecha_nacimiento, s.sexo, s.estatura_cm, s.peso_kg, s.plan,
			d.codigo AS sede, s.carga_id""";
	private static final RowMapper<SocioRespuesta> SOCIO = (fila, numero) -> new SocioRespuesta(fila.getLong("id"),
			fila.getString("cedula"), fila.getString("nombre"), fila.getString("correo"),
			fila.getDate("fecha_nacimiento").toLocalDate(), fila.getString("sexo"), fila.getInt("estatura_cm"),
			fila.getBigDecimal("peso_kg"), fila.getString("plan"), fila.getString("sede"), fila.getLong("carga_id"));

	private final JdbcTemplate jdbc;

	SocioRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** Inserta todo en un solo viaje a la base (batch). Devuelve cuántas filas entraron (sin los duplicados). */
	public int insertar(long cargaId, List<SocioValido> socios) {
		if (socios.isEmpty()) {
			return 0;
		}
		int[][] resultados = jdbc.batchUpdate(INSERTAR, socios, socios.size(), (sentencia, socio) -> {
			sentencia.setString(1, socio.cedula());
			sentencia.setString(2, socio.nombre());
			sentencia.setString(3, socio.correo());
			sentencia.setDate(4, Date.valueOf(socio.fechaNacimiento()));
			sentencia.setString(5, socio.sexo());
			sentencia.setInt(6, socio.estaturaCm());
			sentencia.setBigDecimal(7, socio.pesoKg());
			sentencia.setString(8, socio.plan());
			sentencia.setLong(9, socio.sedeId());
			sentencia.setLong(10, cargaId);
		});
		int insertadas = 0;
		for (int[] tanda : resultados) {
			for (int filas : tanda) {
				insertadas += Math.max(filas, 0);
			}
		}
		return insertadas;
	}

	/**
	 * 10 dígitos: la cédula exacta (índice único). Otro texto: los nombres que empiezan así, sin distinguir mayúsculas
	 * (índice {@code idx_socios_nombre}). Vacío: todos.
	 */
	public Page<SocioRespuesta> buscar(String texto, Pageable pagina) {
		String desde = " FROM socios s JOIN sedes d ON d.id = s.sede_id";
		String filtro;
		Object[] valores;
		if (texto.isEmpty()) {
			filtro = "";
			valores = new Object[0];
		}
		else if (texto.matches("\\d{10}")) {
			filtro = " WHERE s.cedula = ?";
			valores = new Object[] { texto };
		}
		else {
			filtro = " WHERE lower(s.nombre) LIKE ? ESCAPE '\\'";
			valores = new Object[] { escaparLike(texto.toLowerCase(Locale.ROOT)) + "%" };
		}
		long total = jdbc.queryForObject("SELECT count(*)" + desde + filtro, Long.class, valores);
		List<SocioRespuesta> socios = jdbc.query("SELECT " + COLUMNAS + desde + filtro
				+ " ORDER BY lower(s.nombre), s.id LIMIT " + pagina.getPageSize() + " OFFSET " + pagina.getOffset(), SOCIO,
				valores);
		return new PageImpl<>(socios, pagina, total);
	}

	/** % y _ son comodines de LIKE: se escapan para buscar el texto tal cual. */
	private static String escaparLike(String texto) {
		return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}
}
