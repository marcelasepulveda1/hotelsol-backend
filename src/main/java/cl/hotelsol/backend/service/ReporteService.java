package cl.hotelsol.backend.service;

import cl.hotelsol.backend.dto.ReporteVentasResponse;
import cl.hotelsol.backend.dto.ReporteVentasResponse.Fila;
import cl.hotelsol.backend.model.DetalleReserva;
import cl.hotelsol.backend.model.EstadoReserva;
import cl.hotelsol.backend.model.Reserva;
import cl.hotelsol.backend.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;

/** Calcula el reporte de ventas a partir de las reservas (boletas) guardadas en la base de datos. */
@Service
public class ReporteService {

    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("yyyy-MM");

    private final ReservaRepository reservaRepository;

    public ReporteService(ReservaRepository reservaRepository) {
        this.reservaRepository = reservaRepository;
    }

    @Transactional(readOnly = true)
    public ReporteVentasResponse ventas() {
        List<Reserva> reservas = reservaRepository.findAll();
        List<Reserva> ventas = reservas.stream().filter(r -> r.getEstado() != EstadoReserva.CANCELADO).toList();
        List<Reserva> canceladas = reservas.stream().filter(r -> r.getEstado() == EstadoReserva.CANCELADO).toList();

        long totalVendido = ventas.stream().mapToLong(Reserva::getTotal).sum();
        long totalDevuelto = canceladas.stream()
                .mapToLong(r -> r.getMontoDevolucion() == null ? 0 : r.getMontoDevolucion()).sum();
        long retenido = canceladas.stream().mapToLong(Reserva::getTotal).sum() - totalDevuelto;
        int cantidadDevoluciones = (int) canceladas.stream().filter(r -> r.getMontoDevolucion() != null).count();

        // Agrupaciones: TreeMap ordena los meses; LinkedHashMap conserva el orden de llegada
        Map<String, long[]> porMes = new TreeMap<>();
        Map<String, long[]> porHabitacion = new TreeMap<>();
        Map<String, long[]> porServicio = new LinkedHashMap<>();
        for (Reserva r : ventas) {
            sumar(porMes, r.getFechaCreacion().format(MES), r.getTotal());
            sumar(porHabitacion, r.getHabitacion().getCodigo() + " · " + r.getHabitacion().getCategoria().getNombre(), r.getTotal());
            for (DetalleReserva d : r.getDetalles()) {
                if (!d.getDescripcion().startsWith("Habitación")) {
                    sumar(porServicio, d.getDescripcion(), d.getSubtotal(), d.getCantidad());
                }
            }
        }

        List<Fila> servicios = filas(porServicio);
        servicios.sort(Comparator.comparingLong(Fila::cantidad).reversed());

        return new ReporteVentasResponse(
                ventas.size(),
                totalVendido,
                cantidadDevoluciones,
                totalDevuelto,
                totalVendido + retenido,
                ventas.isEmpty() ? 0 : totalVendido / ventas.size(),
                filas(porMes),
                filas(porHabitacion),
                servicios);
    }

    private static void sumar(Map<String, long[]> mapa, String clave, long monto) {
        sumar(mapa, clave, monto, 1);
    }

    private static void sumar(Map<String, long[]> mapa, String clave, long monto, long cantidad) {
        long[] acumulado = mapa.computeIfAbsent(clave, k -> new long[2]);
        acumulado[0] += cantidad;
        acumulado[1] += monto;
    }

    private static List<Fila> filas(Map<String, long[]> mapa) {
        List<Fila> lista = new ArrayList<>();
        mapa.forEach((nombre, v) -> lista.add(new Fila(nombre, v[0], v[1])));
        return lista;
    }
}
