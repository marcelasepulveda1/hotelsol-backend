package cl.hotelsol.backend.service;

import cl.hotelsol.backend.dto.ReservaRequest;
import cl.hotelsol.backend.dto.ReservaResponse;
import cl.hotelsol.backend.exception.ReglaNegocioException;
import cl.hotelsol.backend.model.*;
import cl.hotelsol.backend.repository.ReservaRepository;
import cl.hotelsol.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/** Pruebas unitarias de la lógica de negocio de las reservas (con mocks, sin base de datos). */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository reservaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private HabitacionService habitacionService;
    @Mock
    private ServicioService servicioService;

    @InjectMocks
    private ReservaService reservaService;

    private Usuario cliente;
    private Habitacion habitacion;
    private final LocalDate manana = LocalDate.now().plusDays(1);

    @BeforeEach
    void setUp() {
        cliente = new Usuario("Juan Pérez", "juan@correo.cl", "x", Rol.CLIENTE);
        habitacion = new Habitacion("HB002", "Doble", 2, 65000, true, new Categoria("Doble", ""));
        habitacion.setId(2L);
    }

    @Test
    void crearCalculaNochesYTotalConServicios() {
        Servicio estacionamiento = new Servicio("SV005", "Estacionamiento", 8000);
        when(usuarioRepository.findByCorreo("juan@correo.cl")).thenReturn(Optional.of(cliente));
        when(habitacionService.obtener(2L)).thenReturn(habitacion);
        when(servicioService.obtener(5L)).thenReturn(estacionamiento);
        when(reservaRepository.existeCruce(anyLong(), any(), any(), any())).thenReturn(false);
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> {
            Reserva r = inv.getArgument(0);
            r.setId(7L);
            return r;
        });

        ReservaRequest req = new ReservaRequest(2L, "Juan Pérez", manana, manana.plusDays(3),
                List.of(new ReservaRequest.ServicioItem(5L, 3)));
        ReservaResponse res = reservaService.crear(req, "juan@correo.cl");

        assertThat(res.noches()).isEqualTo(3);
        // HB002 está en oferta: 65.000 - 20% = 52.000 por noche
        assertThat(res.total()).isEqualTo(3 * 52000 + 3 * 8000); // 180.000
        assertThat(res.codigo()).isEqualTo("RS007");
        assertThat(res.estado()).isEqualTo(EstadoReserva.RESERVADO);
        assertThat(res.detalles()).hasSize(2);
    }

    @Test
    void crearRechazaSiLaHabitacionYaEstaReservadaEnEsasFechas() {
        when(usuarioRepository.findByCorreo("juan@correo.cl")).thenReturn(Optional.of(cliente));
        when(habitacionService.obtener(2L)).thenReturn(habitacion);
        when(reservaRepository.existeCruce(anyLong(), any(), any(), any())).thenReturn(true);

        ReservaRequest req = new ReservaRequest(2L, "Juan Pérez", manana, manana.plusDays(2), null);

        assertThatThrownBy(() -> reservaService.crear(req, "juan@correo.cl"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("ya está reservada");
        verify(reservaRepository, never()).save(any());
    }

    @Test
    void crearRechazaCheckOutAnteriorAlCheckIn() {
        ReservaRequest req = new ReservaRequest(2L, "Juan Pérez", manana.plusDays(3), manana, null);

        assertThatThrownBy(() -> reservaService.crear(req, "juan@correo.cl"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("posterior");
    }

    @Test
    void crearRechazaFechasEnElPasado() {
        LocalDate ayer = LocalDate.now().minusDays(1);
        ReservaRequest req = new ReservaRequest(2L, "Juan Pérez", ayer, ayer.plusDays(2), null);

        assertThatThrownBy(() -> reservaService.crear(req, "juan@correo.cl"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("anterior a hoy");
    }

    @Test
    void crearRechazaHabitacionEnMantencion() {
        habitacion.setEstado("Mantención");
        when(usuarioRepository.findByCorreo("juan@correo.cl")).thenReturn(Optional.of(cliente));
        when(habitacionService.obtener(2L)).thenReturn(habitacion);

        ReservaRequest req = new ReservaRequest(2L, "Juan Pérez", manana, manana.plusDays(1), null);

        assertThatThrownBy(() -> reservaService.crear(req, "juan@correo.cl"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("no está disponible");
    }

    @Test
    void noSePuedeCambiarElEstadoDeUnaReservaCancelada() {
        Reserva r = new Reserva();
        r.setEstado(EstadoReserva.CANCELADO);
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> reservaService.cambiarEstado(1L, EstadoReserva.CHECK_IN))
                .isInstanceOf(ReglaNegocioException.class);
    }

    // ---------- Cancelación con devolución ----------

    private Reserva reservaDe(Usuario dueno, LocalDate checkIn) {
        Reserva r = new Reserva();
        r.setId(10L);
        r.setUsuario(dueno);
        r.setHabitacion(habitacion);
        r.setHuesped("Juan Pérez");
        r.setCheckIn(checkIn);
        r.setCheckOut(checkIn.plusDays(2));
        r.setNoches(2);
        r.setTotal(104000);
        r.setEstado(EstadoReserva.RESERVADO);
        return r;
    }

    @Test
    void cancelarConAnticipacionDevuelveElTotalYLiberaLaHabitacion() {
        // Arrange: reserva del mismo cliente con check-in en 10 días
        Reserva r = reservaDe(cliente, LocalDate.now().plusDays(10));
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(r));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));
        // Act
        ReservaResponse res = reservaService.cancelar(10L, "juan@correo.cl", false, "Cambio de planes");
        // Assert
        assertThat(res.estado()).isEqualTo(EstadoReserva.CANCELADO);
        assertThat(res.montoDevolucion()).isEqualTo(104000);
        assertThat(res.motivoCancelacion()).isEqualTo("Cambio de planes");
        assertThat(res.fechaCancelacion()).isNotNull();
    }

    @Test
    void cancelarConMenosDeDosDiasDevuelveLaMitad() {
        Reserva r = reservaDe(cliente, LocalDate.now().plusDays(1));
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(r));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        ReservaResponse res = reservaService.cancelar(10L, "juan@correo.cl", false, null);

        assertThat(res.montoDevolucion()).isEqualTo(52000);
    }

    @Test
    void unClienteNoPuedeCancelarLaReservaDeOtro() {
        Usuario otro = new Usuario("Ana Silva", "ana@correo.cl", "x", Rol.CLIENTE);
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reservaDe(otro, LocalDate.now().plusDays(10))));

        assertThatThrownBy(() -> reservaService.cancelar(10L, "juan@correo.cl", false, null))
                .isInstanceOf(AccessDeniedException.class);
        verify(reservaRepository, never()).save(any());
    }

    @Test
    void noSePuedeCancelarUnaReservaQueYaHizoCheckIn() {
        Reserva r = reservaDe(cliente, LocalDate.now().plusDays(10));
        r.setEstado(EstadoReserva.CHECK_IN);
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> reservaService.cancelar(10L, "juan@correo.cl", true, null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("RESERVADO");
    }

    @Test
    void noSePuedeCancelarSiElCheckInYaPaso() {
        when(reservaRepository.findById(10L)).thenReturn(Optional.of(reservaDe(cliente, LocalDate.now().minusDays(1))));

        assertThatThrownBy(() -> reservaService.cancelar(10L, "juan@correo.cl", false, null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("ya pasó");
    }
}
