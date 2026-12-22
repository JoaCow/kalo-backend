package ec.kalo.rutinas.internal.repository;

import java.util.Optional;

import ec.kalo.rutinas.internal.entity.Musculo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MusculoRepository extends JpaRepository<Musculo, Long> {

	Optional<Musculo> findByCodigo(String codigo);
}
