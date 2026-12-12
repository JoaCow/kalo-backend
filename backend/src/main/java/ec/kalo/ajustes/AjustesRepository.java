package ec.kalo.ajustes;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface AjustesRepository extends JpaRepository<Ajustes, Short> {

	List<Ajustes> findByVersionGreaterThan(long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update Ajustes a set a.metaKcalDiaria = a.metaKcalDiaria")
	void reenviar();
}
