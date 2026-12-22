package ec.kalo.rutinas.internal.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import ec.kalo.rutinas.internal.entity.EjercicioCatalogo;
import ec.kalo.rutinas.internal.entity.SerieRealizada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SerieRealizadaRepository extends JpaRepository<SerieRealizada, Long> {

	/** Series no borradas de un ejercicio del catálogo, en el orden en que se hicieron. */
	List<SerieRealizada> findByCatalogoAndBorradoFalseOrderByRealizadaEnAscIdAsc(EjercicioCatalogo catalogo);

	Optional<SerieRealizada> findByIdAndUsuarioIdAndBorradoFalse(long id, long usuarioId);

	Optional<SerieRealizada> findByUuidAndUsuarioId(UUID uuid, long usuarioId);

	List<SerieRealizada> findByUsuarioIdAndVersionGreaterThanOrderByVersion(long usuarioId, long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update SerieRealizada s set s.borrado = s.borrado where s.id = :id")
	void reenviar(long id);
}
