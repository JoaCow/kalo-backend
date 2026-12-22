package ec.kalo.alimentos.internal.repository;

import java.util.List;
import java.util.Optional;

import ec.kalo.alimentos.internal.entity.ProductoPropio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ProductoPropioRepository extends JpaRepository<ProductoPropio, Long> {

	Optional<ProductoPropio> findByUsuarioIdAndCodigoBarras(long usuarioId, String codigoBarras);

	boolean existsByUsuarioIdAndCodigoBarras(long usuarioId, String codigoBarras);

	List<ProductoPropio> findByUsuarioIdAndVersionGreaterThanOrderByVersion(long usuarioId, long version);

	/** Un UPDATE sin cambios: basta para que la base le dé una versión nueva y vuelva a bajar al iPhone. */
	@Modifying
	@Query("update ProductoPropio p set p.nombre = p.nombre where p.id = :id")
	void reenviar(long id);
}
