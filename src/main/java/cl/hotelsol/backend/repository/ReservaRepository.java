package cl.hotelsol.backend.repository;

import cl.hotelsol.backend.model.EstadoReserva;
import cl.hotelsol.backend.model.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByUsuarioCorreoOrderByFechaCreacionDesc(String correo);

    List<Reserva> findAllByOrderByFechaCreacionDesc();

    boolean existsByHabitacionId(Long habitacionId);

    /**
     * Regla de negocio para evitar la sobreventa: dos rangos de fechas se cruzan
     * si uno empieza antes de que el otro termine.
     */
    @Query("""
            select case when count(r) > 0 then true else false end from Reserva r
            where r.habitacion.id = :habitacionId
              and r.estado in :estados
              and r.checkIn < :checkOut
              and :checkIn < r.checkOut
            """)
    boolean existeCruce(@Param("habitacionId") Long habitacionId,
                        @Param("checkIn") LocalDate checkIn,
                        @Param("checkOut") LocalDate checkOut,
                        @Param("estados") Collection<EstadoReserva> estados);
}
