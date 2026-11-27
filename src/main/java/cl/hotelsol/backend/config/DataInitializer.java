package cl.hotelsol.backend.config;

import cl.hotelsol.backend.model.*;
import cl.hotelsol.backend.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Carga los datos iniciales del caso HotelSol la primera vez que se inicia la aplicación
 * (si la base de datos está vacía).
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final HabitacionRepository habitacionRepository;
    private final ServicioRepository servicioRepository;
    private final ReservaRepository reservaRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UsuarioRepository usuarioRepository, CategoriaRepository categoriaRepository,
                           HabitacionRepository habitacionRepository, ServicioRepository servicioRepository,
                           ReservaRepository reservaRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaRepository = categoriaRepository;
        this.habitacionRepository = habitacionRepository;
        this.servicioRepository = servicioRepository;
        this.reservaRepository = reservaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        // ---------- Usuarios (uno por rol) ----------
        Usuario admin = usuarioRepository.save(new Usuario("Administrador", "admin@hotelsol.cl",
                passwordEncoder.encode("admin123"), Rol.ADMIN));
        usuarioRepository.save(new Usuario("Vendedor Recepción", "vendedor@hotelsol.cl",
                passwordEncoder.encode("vendedor123"), Rol.VENDEDOR));
        Usuario juan = usuarioRepository.save(new Usuario("Juan Pérez", "juan@correo.cl",
                passwordEncoder.encode("juan123"), Rol.CLIENTE));

        // ---------- Categorías (tipos de habitación) ----------
        Map<String, Categoria> cat = new LinkedHashMap<>();
        cat.put("Single", new Categoria("Single", "Habitación para 1 persona"));
        cat.put("Doble", new Categoria("Doble", "Cama de 2 plazas"));
        cat.put("Doble Twin", new Categoria("Doble Twin", "2 camas de 1 plaza"));
        cat.put("Superior", new Categoria("Superior", "Habitación amplia con vista"));
        cat.put("Suite", new Categoria("Suite", "Suite con sala de estar"));
        cat.put("Familiar", new Categoria("Familiar", "Para grupos familiares"));
        cat.replaceAll((k, v) -> categoriaRepository.save(v));

        // ---------- Habitaciones HB001 - HB006 ----------
        Habitacion hb001 = habitacionRepository.save(new Habitacion("HB001",
                "Habitación individual con cama de 1 plaza.", 1, 45000, false, cat.get("Single")));
        Habitacion hb002 = habitacionRepository.save(new Habitacion("HB002",
                "Habitación con cama de 2 plazas.", 2, 65000, true, cat.get("Doble")));
        Habitacion hb003 = habitacionRepository.save(new Habitacion("HB003",
                "Habitación con 2 camas de 1 plaza.", 2, 70000, false, cat.get("Doble Twin")));
        habitacionRepository.save(new Habitacion("HB004",
                "Habitación amplia con vista a la ciudad.", 2, 90000, true, cat.get("Superior")));
        Habitacion hb005 = habitacionRepository.save(new Habitacion("HB005",
                "Suite con sala de estar y jacuzzi.", 3, 150000, false, cat.get("Suite")));
        Habitacion hb006 = habitacionRepository.save(new Habitacion("HB006",
                "Habitación con 2 camas de 2 plazas.", 4, 120000, false, cat.get("Familiar")));

        // ---------- Servicios ----------
        Servicio desayuno = servicioRepository.save(new Servicio("SV001", "Desayuno buffet", 0));
        servicioRepository.save(new Servicio("SV002", "Almuerzo", 12000));
        servicioRepository.save(new Servicio("SV003", "Cena", 18000));
        Servicio estacionamiento = servicioRepository.save(new Servicio("SV005", "Estacionamiento", 8000));
        servicioRepository.save(new Servicio("SV007", "Lavandería", 5000));

        // ---------- Reservas del caso RS001 - RS005 ----------
        reserva(juan, "Juan Pérez", hb002, "2026-10-20", "2026-10-23", EstadoReserva.RESERVADO, desayuno, 3);
        reserva(admin, "María González", hb005, "2026-10-21", "2026-10-25", EstadoReserva.RESERVADO, estacionamiento, 4);
        reserva(admin, "Carlos Muñoz", hb001, "2026-10-19", "2026-10-20", EstadoReserva.HOSPEDADO, null, 0);
        reserva(admin, "Ana Silva", hb006, "2026-10-22", "2026-10-28", EstadoReserva.RESERVADO, null, 0);
        reserva(admin, "Pedro Rojas", hb003, "2026-10-18", "2026-10-19", EstadoReserva.CHECK_OUT, null, 0);
    }

    private void reserva(Usuario usuario, String huesped, Habitacion hab, String in, String out,
                         EstadoReserva estado, Servicio servicio, int cantidadServicio) {
        LocalDate checkIn = LocalDate.parse(in);
        LocalDate checkOut = LocalDate.parse(out);
        int noches = (int) java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);

        Reserva r = new Reserva();
        r.setUsuario(usuario);
        r.setHuesped(huesped);
        r.setHabitacion(hab);
        r.setCheckIn(checkIn);
        r.setCheckOut(checkOut);
        r.setNoches(noches);
        r.setEstado(estado);
        r.agregarDetalle(DetalleReserva.deHabitacion(hab, noches));
        if (servicio != null) {
            r.agregarDetalle(DetalleReserva.deServicio(servicio, cantidadServicio));
        }
        r.setTotal(r.getDetalles().stream().mapToInt(DetalleReserva::getSubtotal).sum());
        Reserva guardada = reservaRepository.save(r);
        guardada.setCodigo(String.format("RS%03d", guardada.getId()));
        reservaRepository.save(guardada);
    }
}
