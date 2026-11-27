package cl.hotelsol.backend.service;

import cl.hotelsol.backend.dto.HabitacionRequest;
import cl.hotelsol.backend.exception.RecursoNoEncontradoException;
import cl.hotelsol.backend.exception.ReglaNegocioException;
import cl.hotelsol.backend.model.Habitacion;
import cl.hotelsol.backend.repository.HabitacionRepository;
import cl.hotelsol.backend.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class HabitacionService {

    private final HabitacionRepository habitacionRepository;
    private final ReservaRepository reservaRepository;
    private final CategoriaService categoriaService;

    public HabitacionService(HabitacionRepository habitacionRepository, ReservaRepository reservaRepository,
                             CategoriaService categoriaService) {
        this.habitacionRepository = habitacionRepository;
        this.reservaRepository = reservaRepository;
        this.categoriaService = categoriaService;
    }

    public List<Habitacion> listar(Long categoriaId) {
        return categoriaId == null ? habitacionRepository.findAll() : habitacionRepository.findByCategoriaId(categoriaId);
    }

    public Habitacion obtener(Long id) {
        return habitacionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Habitación no encontrada: " + id));
    }

    /** Habitaciones que se pueden reservar en ese rango de fechas (regla anti-sobreventa). */
    public List<Habitacion> disponibles(LocalDate checkIn, LocalDate checkOut) {
        ReservaService.validarFechas(checkIn, checkOut);
        return habitacionRepository.findAll().stream()
                .filter(h -> "Disponible".equals(h.getEstado()))
                .filter(h -> !reservaRepository.existeCruce(h.getId(), checkIn, checkOut, ReservaService.ESTADOS_ACTIVOS))
                .toList();
    }

    @Transactional
    public Habitacion crear(HabitacionRequest req) {
        if (habitacionRepository.existsByCodigo(req.codigo())) {
            throw new ReglaNegocioException("Ya existe una habitación con el código " + req.codigo(), true);
        }
        Habitacion h = new Habitacion();
        copiar(req, h);
        return habitacionRepository.save(h);
    }

    @Transactional
    public Habitacion actualizar(Long id, HabitacionRequest req) {
        Habitacion h = obtener(id);
        if (!h.getCodigo().equals(req.codigo()) && habitacionRepository.existsByCodigo(req.codigo())) {
            throw new ReglaNegocioException("Ya existe una habitación con el código " + req.codigo(), true);
        }
        copiar(req, h);
        return habitacionRepository.save(h);
    }

    @Transactional
    public void eliminar(Long id) {
        Habitacion h = obtener(id);
        if (reservaRepository.existsByHabitacionId(id)) {
            throw new ReglaNegocioException(
                    "No se puede eliminar: la habitación tiene reservas. Puedes cambiar su estado a Mantención.", true);
        }
        habitacionRepository.delete(h);
    }

    private void copiar(HabitacionRequest req, Habitacion h) {
        h.setCodigo(req.codigo());
        h.setDescripcion(req.descripcion());
        h.setCapacidad(req.capacidad());
        h.setPrecio(req.precio());
        h.setEstado(req.estado() == null ? "Disponible" : req.estado());
        h.setOferta(Boolean.TRUE.equals(req.oferta()));
        h.setCategoria(categoriaService.obtener(req.categoriaId()));
    }
}
