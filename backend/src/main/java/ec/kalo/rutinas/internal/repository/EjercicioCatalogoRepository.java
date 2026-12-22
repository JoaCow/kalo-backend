package ec.kalo.rutinas.internal.repository;

import java.util.Optional;

import ec.kalo.rutinas.internal.entity.EjercicioCatalogo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EjercicioCatalogoRepository extends JpaRepository<EjercicioCatalogo, Long> {

	Optional<EjercicioCatalogo> findByUsuarioIdAndNombreNormalizado(long usuarioId, String nombreNormalizado);
}
