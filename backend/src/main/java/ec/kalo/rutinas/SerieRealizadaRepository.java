package ec.kalo.rutinas;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface SerieRealizadaRepository extends JpaRepository<SerieRealizada, Long> {

	/** Series no borradas de un ejercicio (por su nombre normalizado), en el orden en que se hicieron. */
	List<SerieRealizada> findByEjercicioAndBorradoFalseOrderByRealizadaEnAscIdAsc(String ejercicio);

	Optional<SerieRealizada> findByIdAndBorradoFalse(long id);

	Optional<SerieRealizada> findByUuid(UUID uuid);

	List<SerieRealizada> findByVersionGreaterThanOrderByVersion(long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update SerieRealizada s set s.borrado = s.borrado where s.id = :id")
	void reenviar(long id);
}
