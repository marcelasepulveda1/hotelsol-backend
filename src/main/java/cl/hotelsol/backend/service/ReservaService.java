package cl.hotelsol.backend.service;

import cl.hotelsol.backend.dto.ReservaRequest;
import cl.hotelsol.backend.dto.ReservaResponse;
import cl.hotelsol.backend.exception.RecursoNoEncontradoException;
import cl.hotelsol.backend.exception.ReglaNegocioException;
import cl.hotelsol.backend.model.*;
import cl.hotelsol.backend.repository.ReservaRepository;
import cl.hotelsol.backend.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Lógica de negocio de las reservas (la "boleta" del modelo). */
@Service
public class ReservaService {

    /** Estados que ocupan la habitación (una reserva cancelada o con check-out ya no la ocupa). */
    public static final Set<EstadoReserva> ESTADOS_ACTIVOS =
            EnumSet.of(EstadoReserva.RESERVADO, EstadoReserva.CHECK_IN, EstadoReserva.HOSPEDADO);

    public static final int MAX_NOCHES = 30;

    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final HabitacionService habitacionService;
    private final ServicioService servicioService;

    public ReservaService(ReservaRepository reservaRepository, UsuarioRepository usuarioRepository,
                          HabitacionService habitacionService, ServicioService servicioService) {
        this.reservaRepository = reservaRepository;
        this.usuarioRepository = usuarioRepository;
        this.habitacionService = habitacionService;
        this.servicioService = servicioService;
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> listar() {
        return reservaRepository.findAllByOrderByFechaCreacionDesc().stream().map(ReservaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> listarDeUsuario(String correo) {
        return reservaRepository.findByUsuarioCorreoOrderByFechaCreacionDesc(correo).stream()
                .map(ReservaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ReservaResponse obtener(Long id) {
        return ReservaResponse.de(buscar(id));
    }

    /**
     * Crea una reserva aplicando las reglas del negocio:
     * 1. Fechas válidas (check-out después del check-in, no en el pasado, máximo 30 noches).
     * 2. La habitación debe estar en estado Disponible.
     * 3. No puede cruzarse con otra reserva activa de la misma habitación (evita la sobreventa).
     * 4. El total se calcula en el servidor: noches × precio + servicios.
     */
    @Transactional
    public ReservaResponse crear(ReservaRequest req, String correoUsuario) {
        validarFechas(req.checkIn(), req.checkOut());
        if (req.checkIn().isBefore(LocalDate.now())) {
            throw new ReglaNegocioException("La fecha de check-in no puede ser anterior a hoy");
        }

        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        Habitacion habitacion = habitacionService.obtener(req.habitacionId());

        if (!"Disponible".equals(habitacion.getEstado())) {
            throw new ReglaNegocioException("La habitación " + habitacion.getCodigo() + " no está disponible", true);
        }
        if (reservaRepository.existeCruce(habitacion.getId(), req.checkIn(), req.checkOut(), ESTADOS_ACTIVOS)) {
            throw new ReglaNegocioException(
                    "La habitación " + habitacion.getCodigo() + " ya está reservada en esas fechas", true);
        }

        int noches = (int) ChronoUnit.DAYS.between(req.checkIn(), req.checkOut());

        Reserva reserva = new Reserva();
        reserva.setUsuario(usuario);
        reserva.setHuesped(req.huesped());
        reserva.setHabitacion(habitacion);
        reserva.setCheckIn(req.checkIn());
        reserva.setCheckOut(req.checkOut());
        reserva.setNoches(noches);
        reserva.setEstado(EstadoReserva.RESERVADO);

        reserva.agregarDetalle(DetalleReserva.deHabitacion(habitacion, noches));
        if (req.servicios() != null) {
            for (ReservaRequest.ServicioItem item : req.servicios()) {
                Servicio servicio = servicioService.obtener(item.servicioId());
                reserva.agregarDetalle(DetalleReserva.deServicio(servicio, item.cantidad()));
            }
        }
        reserva.setTotal(reserva.getDetalles().stream().mapToInt(DetalleReserva::getSubtotal).sum());

        Reserva guardada = reservaRepository.save(reserva);
        guardada.setCodigo(String.format("RS%03d", guardada.getId()));
        return ReservaResponse.de(reservaRepository.save(guardada));
    }

    @Transactional
    public ReservaResponse cambiarEstado(Long id, EstadoReserva nuevoEstado) {
        Reserva reserva = buscar(id);
        if (reserva.getEstado() == EstadoReserva.CANCELADO || reserva.getEstado() == EstadoReserva.CHECK_OUT) {
            throw new ReglaNegocioException("La reserva ya está cerrada (" + reserva.getEstado() + ")");
        }
        reserva.setEstado(nuevoEstado);
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    /** Días de anticipación para devolver el 100%; con menos aviso se devuelve el 50%. */
    public static final int DIAS_DEVOLUCION_TOTAL = 2;

    /**
     * Cancela una reserva y registra la devolución del dinero (devolución de "producto").
     * Reglas:
     * 1. El cliente solo puede cancelar SUS reservas; el administrador puede cancelar cualquiera.
     * 2. Solo se cancela una reserva en estado RESERVADO y cuya fecha de check-in no haya pasado.
     * 3. Con 2 o más días de anticipación al check-in se devuelve el 100% del total; con menos, el 50%.
     * 4. La reserva queda CANCELADO y la habitación vuelve a estar libre en esas fechas.
     */
    @Transactional
    public ReservaResponse cancelar(Long id, String correoUsuario, boolean esAdmin, String motivo) {
        Reserva reserva = buscar(id);
        if (!esAdmin && !reserva.getUsuario().getCorreo().equals(correoUsuario)) {
            throw new AccessDeniedException("No puedes cancelar una reserva de otro usuario");
        }
        if (reserva.getEstado() != EstadoReserva.RESERVADO) {
            throw new ReglaNegocioException("Solo se pueden cancelar reservas en estado RESERVADO (estado actual: "
                    + reserva.getEstado() + ")", true);
        }
        if (reserva.getCheckIn().isBefore(LocalDate.now())) {
            throw new ReglaNegocioException("No se puede cancelar: la fecha de check-in ya pasó", true);
        }
        reserva.setMontoDevolucion(calcularDevolucion(reserva.getTotal(), LocalDate.now(), reserva.getCheckIn()));
        reserva.setFechaCancelacion(LocalDateTime.now());
        reserva.setMotivoCancelacion(motivo == null || motivo.isBlank() ? null : motivo.trim());
        reserva.setEstado(EstadoReserva.CANCELADO);
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    /** 100% si se cancela con 2 o más días de anticipación al check-in; si no, 50%. */
    public static int calcularDevolucion(int total, LocalDate hoy, LocalDate checkIn) {
        long dias = ChronoUnit.DAYS.between(hoy, checkIn);
        return dias >= DIAS_DEVOLUCION_TOTAL ? total : total / 2;
    }

    @Transactional
    public void eliminar(Long id) {
        reservaRepository.delete(buscar(id));
    }

    private Reserva buscar(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Reserva no encontrada: " + id));
    }

    public static void validarFechas(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new ReglaNegocioException("Debes indicar las fechas de check-in y check-out");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ReglaNegocioException("La fecha de check-out debe ser posterior al check-in");
        }
        if (ChronoUnit.DAYS.between(checkIn, checkOut) > MAX_NOCHES) {
            throw new ReglaNegocioException("La reserva no puede superar las " + MAX_NOCHES + " noches");
        }
    }
}
