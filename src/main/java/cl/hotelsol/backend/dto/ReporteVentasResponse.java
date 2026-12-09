package cl.hotelsol.backend.dto;

import java.util.List;

/** Reporte de ventas del hotel para el panel del administrador. */
public record ReporteVentasResponse(
        int cantidadVentas,          // reservas vigentes o ya realizadas (no canceladas)
        long totalVendido,           // suma de esas reservas
        int cantidadDevoluciones,    // reservas canceladas con devolución
        long totalDevuelto,          // dinero devuelto a los clientes
        long ingresoNeto,            // lo vendido + lo que se retuvo de las canceladas
        long ticketPromedio,         // venta promedio por reserva
        List<Fila> ventasPorMes,
        List<Fila> ventasPorHabitacion,
        List<Fila> serviciosMasVendidos) {

    /** Una fila del reporte: nombre del grupo, cantidad y monto. */
    public record Fila(String nombre, long cantidad, long total) {
    }
}
