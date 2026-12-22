package ec.kalo.ajustes.internal.repository;

import java.util.List;
import java.util.Optional;

import ec.kalo.ajustes.internal.entity.Ajustes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AjustesRepository extends JpaRepository<Ajustes, Short> {

	Optional<Ajustes> findByUsuarioId(long usuarioId);

	List<Ajustes> findByUsuarioIdAndVersionGreaterThan(long usuarioId, long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update Ajustes a set a.metaKcalDiaria = a.metaKcalDiaria where a.usuarioId = :usuarioId")
	void reenviar(long usuarioId);
}
