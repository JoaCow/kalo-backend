package ec.kalo.peso;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface RegistroPesoRepository extends JpaRepository<RegistroPeso, Long> {

	/** Historial sin los borrados, del más reciente al más antiguo. */
	List<RegistroPeso> findByBorradoFalseOrderByFechaDescIdDesc();

	Optional<RegistroPeso> findByIdAndBorradoFalse(long id);

	Optional<RegistroPeso> findByUuid(UUID uuid);

	List<RegistroPeso> findByVersionGreaterThanOrderByVersion(long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update RegistroPeso r set r.borrado = r.borrado where r.id = :id")
	void reenviar(long id);
}
