package cl.hotelsol.backend.dto;

import cl.hotelsol.backend.model.DetalleReserva;
import cl.hotelsol.backend.model.EstadoReserva;
import cl.hotelsol.backend.model.Reserva;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Reserva (boleta) con su detalle, tal como la ve el frontend. */
public record ReservaResponse(
        Long id,
        String codigo,
        String huesped,
        String correoUsuario,
        Long habitacionId,
        String habitacionCodigo,
        String categoria,
        LocalDate checkIn,
        LocalDate checkOut,
        Integer noches,
        Integer total,
        EstadoReserva estado,
        LocalDateTime fechaCreacion,
        List<Detalle> detalles,
        LocalDateTime fechaCancelacion,
        Integer montoDevolucion,
        String motivoCancelacion) {

    public record Detalle(String descripcion, Integer cantidad, Integer precioUnitario, Integer subtotal) {
        static Detalle de(DetalleReserva d) {
            return new Detalle(d.getDescripcion(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal());
        }
    }

    public static ReservaResponse de(Reserva r) {
        return new ReservaResponse(
                r.getId(),
                r.getCodigo(),
                r.getHuesped(),
                r.getUsuario().getCorreo(),
                r.getHabitacion().getId(),
                r.getHabitacion().getCodigo(),
                r.getHabitacion().getCategoria().getNombre(),
                r.getCheckIn(),
                r.getCheckOut(),
                r.getNoches(),
                r.getTotal(),
                r.getEstado(),
                r.getFechaCreacion(),
                r.getDetalles().stream().map(Detalle::de).toList(),
                r.getFechaCancelacion(),
                r.getMontoDevolucion(),
                r.getMotivoCancelacion());
    }
}
