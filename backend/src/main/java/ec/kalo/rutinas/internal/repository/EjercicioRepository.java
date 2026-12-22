package ec.kalo.rutinas.internal.repository;

import java.util.Optional;

import ec.kalo.rutinas.internal.entity.Ejercicio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EjercicioRepository extends JpaRepository<Ejercicio, Long> {

	/** El ejercicio solo si su rutina es de ese usuario: el de otro usuario no existe para él. */
	Optional<Ejercicio> findByIdAndRutinaUsuarioId(long id, long usuarioId);
}
