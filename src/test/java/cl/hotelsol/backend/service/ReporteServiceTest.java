package cl.hotelsol.backend.service;

import cl.hotelsol.backend.dto.ReporteVentasResponse;
import cl.hotelsol.backend.model.*;
import cl.hotelsol.backend.repository.ReservaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Pruebas del reporte de ventas (con mocks, sin base de datos). */
@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private ReservaRepository reservaRepository;

    @InjectMocks
    private ReporteService reporteService;

    private final Habitacion doble = new Habitacion("HB002", "Doble", 2, 65000, true, new Categoria("Doble", ""));
    private final Servicio estacionamiento = new Servicio("SV005", "Estacionamiento", 8000);

    private Reserva reserva(EstadoReserva estado, int noches, LocalDateTime creada, Integer devolucion) {
        Reserva r = new Reserva();
        r.setHabitacion(doble);
        r.setCheckIn(LocalDate.now().plusDays(5));
        r.setCheckOut(LocalDate.now().plusDays(5 + noches));
        r.setNoches(noches);
        r.setEstado(estado);
        r.setFechaCreacion(creada);
        r.agregarDetalle(DetalleReserva.deHabitacion(doble, noches));
        r.agregarDetalle(DetalleReserva.deServicio(estacionamiento, noches));
        r.setTotal(r.getDetalles().stream().mapToInt(DetalleReserva::getSubtotal).sum());
        r.setMontoDevolucion(devolucion);
        return r;
    }

    @Test
    void calculaTotalesDevolucionesYAgrupaPorMesHabitacionYServicio() {
        // Arrange: 2 ventas (noviembre y diciembre) y 1 cancelada con devolución del 50%
        Reserva nov = reserva(EstadoReserva.CHECK_OUT, 2, LocalDateTime.of(2026, 11, 10, 12, 0), null); // 2*52000 + 2*8000 = 120000
        Reserva dic = reserva(EstadoReserva.RESERVADO, 1, LocalDateTime.of(2026, 12, 3, 12, 0), null);  // 52000 + 8000 = 60000
        Reserva cancelada = reserva(EstadoReserva.CANCELADO, 1, LocalDateTime.of(2026, 12, 4, 12, 0), 30000);
        when(reservaRepository.findAll()).thenReturn(List.of(nov, dic, cancelada));

        // Act
        ReporteVentasResponse rep = reporteService.ventas();

        // Assert
        assertThat(rep.cantidadVentas()).isEqualTo(2);
        assertThat(rep.totalVendido()).isEqualTo(180000);
        assertThat(rep.cantidadDevoluciones()).isEqualTo(1);
        assertThat(rep.totalDevuelto()).isEqualTo(30000);
        assertThat(rep.ingresoNeto()).isEqualTo(180000 + 30000); // se retuvo la otra mitad de la cancelada
        assertThat(rep.ticketPromedio()).isEqualTo(90000);
        assertThat(rep.ventasPorMes()).extracting(ReporteVentasResponse.Fila::nombre).containsExactly("2026-11", "2026-12");
        assertThat(rep.ventasPorHabitacion()).singleElement().satisfies(f -> {
            assertThat(f.nombre()).isEqualTo("HB002 · Doble");
            assertThat(f.cantidad()).isEqualTo(2);
        });
        assertThat(rep.serviciosMasVendidos()).singleElement().satisfies(f -> {
            assertThat(f.nombre()).isEqualTo("Estacionamiento");
            assertThat(f.cantidad()).isEqualTo(3); // 2 + 1 días de estacionamiento
            assertThat(f.total()).isEqualTo(24000);
        });
    }

    @Test
    void sinReservasElReporteQuedaEnCero() {
        when(reservaRepository.findAll()).thenReturn(List.of());
        ReporteVentasResponse rep = reporteService.ventas();
        assertThat(rep.totalVendido()).isZero();
        assertThat(rep.ticketPromedio()).isZero();
        assertThat(rep.ventasPorMes()).isEmpty();
    }
}
