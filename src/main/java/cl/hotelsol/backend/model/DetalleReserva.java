package cl.hotelsol.backend.model;

import jakarta.persistence.*;

/**
 * Tabla DETALLE_BOLETA del modelo: cada línea de la reserva.
 * Puede ser la habitación (cantidad = noches) o un servicio adicional.
 */
@Entity
@Table(name = "detalle_reserva")
public class DetalleReserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reserva_id", nullable = false)
    private Reserva reserva;

    /** Relación DETALLE_BOLETA ← PRODUCTO (si la línea es la habitación). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "habitacion_id")
    private Habitacion habitacion;

    /** Si la línea es un servicio adicional. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;

    @Column(nullable = false, length = 150)
    private String descripcion;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "precio_unitario", nullable = false)
    private Integer precioUnitario;

    @Column(nullable = false)
    private Integer subtotal;

    public DetalleReserva() {
    }

    public static DetalleReserva deHabitacion(Habitacion habitacion, int noches) {
        DetalleReserva d = new DetalleReserva();
        d.habitacion = habitacion;
        d.descripcion = "Habitación " + habitacion.getCodigo() + " - " + habitacion.getCategoria().getNombre()
                + (habitacion.isOferta() ? " (oferta -" + Habitacion.DESCUENTO_OFERTA + "%)" : "");
        d.cantidad = noches;
        d.precioUnitario = habitacion.getPrecioFinal();
        d.subtotal = noches * habitacion.getPrecioFinal();
        return d;
    }

    public static DetalleReserva deServicio(Servicio servicio, int cantidad) {
        DetalleReserva d = new DetalleReserva();
        d.servicio = servicio;
        d.descripcion = servicio.getNombre();
        d.cantidad = cantidad;
        d.precioUnitario = servicio.getPrecio();
        d.subtotal = cantidad * servicio.getPrecio();
        return d;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Reserva getReserva() { return reserva; }
    public void setReserva(Reserva reserva) { this.reserva = reserva; }
    public Habitacion getHabitacion() { return habitacion; }
    public void setHabitacion(Habitacion habitacion) { this.habitacion = habitacion; }
    public Servicio getServicio() { return servicio; }
    public void setServicio(Servicio servicio) { this.servicio = servicio; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }
    public Integer getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(Integer precioUnitario) { this.precioUnitario = precioUnitario; }
    public Integer getSubtotal() { return subtotal; }
    public void setSubtotal(Integer subtotal) { this.subtotal = subtotal; }
}
