package cl.hotelsol.backend.repository;

import cl.hotelsol.backend.model.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    boolean existsByCodigo(String codigo);
}
