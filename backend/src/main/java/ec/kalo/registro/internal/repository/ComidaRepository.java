package ec.kalo.registro.internal.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import ec.kalo.registro.internal.entity.Comida;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ComidaRepository extends JpaRepository<Comida, Long> {

	/** Comidas no borradas con {@code inicio <= consumidaEn < fin}, de la más reciente a la más antigua. */
	@Query("""
			select c from Comida c
			where c.usuarioId = :usuarioId and c.consumidaEn >= :inicio and c.consumidaEn < :fin and c.borrado = false
			order by c.consumidaEn desc""")
	List<Comida> buscarEntre(long usuarioId, LocalDateTime inicio, LocalDateTime fin);

	/** Una página de las comidas no borradas, en el orden que diga {@code pagina}. */
	@Query("select c from Comida c where c.usuarioId = :usuarioId and c.borrado = false")
	Page<Comida> buscarNoBorradas(long usuarioId, Pageable pagina);

	/** Una página de las comidas no borradas con {@code inicio <= consumidaEn < fin}. */
	@Query("""
			select c from Comida c
			where c.usuarioId = :usuarioId and c.consumidaEn >= :inicio and c.consumidaEn < :fin and c.borrado = false""")
	Page<Comida> buscarNoBorradasEntre(long usuarioId, LocalDateTime inicio, LocalDateTime fin, Pageable pagina);

	Optional<Comida> findByIdAndUsuarioIdAndBorradoFalse(long id, long usuarioId);

	Optional<Comida> findByUuidAndUsuarioId(UUID uuid, long usuarioId);

	List<Comida> findByUsuarioIdAndVersionGreaterThanOrderByVersion(long usuarioId, long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update Comida c set c.borrado = c.borrado where c.id = :id")
	void reenviar(long id);
}
