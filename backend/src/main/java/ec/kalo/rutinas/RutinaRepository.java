package ec.kalo.rutinas;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface RutinaRepository extends JpaRepository<Rutina, Long> {

	/** Trae las rutinas no borradas y sus ejercicios en una sola consulta, en vez de una más por rutina. */
	@EntityGraph(attributePaths = "ejercicios")
	List<Rutina> findByBorradoFalse();

	Optional<Rutina> findByIdAndBorradoFalse(long id);

	Optional<Rutina> findByUuid(UUID uuid);

	@EntityGraph(attributePaths = "ejercicios")
	List<Rutina> findByVersionGreaterThanOrderByVersion(long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update Rutina r set r.borrado = r.borrado where r.id = :id")
	void reenviar(long id);
}
