package ec.kalo.alimentos;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ProductoPropioRepository extends JpaRepository<ProductoPropio, String> {

	List<ProductoPropio> findByVersionGreaterThanOrderByVersion(long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update ProductoPropio p set p.nombre = p.nombre where p.codigoBarras = :codigoBarras")
	void reenviar(String codigoBarras);
}
