package cl.hotelsol.backend.repository;

import cl.hotelsol.backend.model.Habitacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HabitacionRepository extends JpaRepository<Habitacion, Long> {

    Optional<Habitacion> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    List<Habitacion> findByCategoriaId(Long categoriaId);

    boolean existsByCategoriaId(Long categoriaId);
}
