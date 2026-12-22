package ec.kalo.rutinas.internal.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import ec.kalo.rutinas.internal.entity.Rutina;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RutinaRepository extends JpaRepository<Rutina, Long> {

	/** Trae las rutinas no borradas y sus ejercicios en una sola consulta, en vez de una más por rutina. */
	@EntityGraph(attributePaths = "ejercicios")
	List<Rutina> findByUsuarioIdAndBorradoFalse(long usuarioId);

	Optional<Rutina> findByIdAndUsuarioIdAndBorradoFalse(long id, long usuarioId);

	Optional<Rutina> findByUuidAndUsuarioId(UUID uuid, long usuarioId);

	@EntityGraph(attributePaths = "ejercicios")
	List<Rutina> findByUsuarioIdAndVersionGreaterThanOrderByVersion(long usuarioId, long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update Rutina r set r.borrado = r.borrado where r.id = :id")
	void reenviar(long id);
}
