package ec.kalo.peso.internal.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import ec.kalo.peso.internal.entity.RegistroPeso;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RegistroPesoRepository extends JpaRepository<RegistroPeso, Long> {

	/** Historial sin los borrados, del más reciente al más antiguo. */
	List<RegistroPeso> findByUsuarioIdAndBorradoFalseOrderByFechaDescIdDesc(long usuarioId);

	/** Una página de los registros no borrados, en el orden que diga {@code pagina}. */
	Page<RegistroPeso> findByUsuarioIdAndBorradoFalse(long usuarioId, Pageable pagina);

	Optional<RegistroPeso> findByIdAndUsuarioIdAndBorradoFalse(long id, long usuarioId);

	Optional<RegistroPeso> findByUuidAndUsuarioId(UUID uuid, long usuarioId);

	List<RegistroPeso> findByUsuarioIdAndVersionGreaterThanOrderByVersion(long usuarioId, long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update RegistroPeso r set r.borrado = r.borrado where r.id = :id")
	void reenviar(long id);
}
