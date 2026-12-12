package ec.kalo.registro;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ComidaRepository extends JpaRepository<Comida, Long> {

	/** Comidas no borradas con {@code inicio <= consumidaEn < fin}, de la más reciente a la más antigua. */
	@Query("""
			select c from Comida c
			where c.consumidaEn >= :inicio and c.consumidaEn < :fin and c.borrado = false
			order by c.consumidaEn desc""")
	List<Comida> buscarEntre(LocalDateTime inicio, LocalDateTime fin);

	Optional<Comida> findByIdAndBorradoFalse(long id);

	Optional<Comida> findByUuid(UUID uuid);

	List<Comida> findByVersionGreaterThanOrderByVersion(long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update Comida c set c.borrado = c.borrado where c.id = :id")
	void reenviar(long id);
}
