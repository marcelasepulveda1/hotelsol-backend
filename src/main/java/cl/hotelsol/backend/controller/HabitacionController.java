package cl.hotelsol.backend.controller;

import cl.hotelsol.backend.dto.HabitacionRequest;
import cl.hotelsol.backend.model.Habitacion;
import cl.hotelsol.backend.service.HabitacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/habitaciones")
@Tag(name = "Habitaciones", description = "Productos de la tienda (público: GET; ADMIN: crear, editar, eliminar)")
public class HabitacionController {

    private final HabitacionService habitacionService;

    public HabitacionController(HabitacionService habitacionService) {
        this.habitacionService = habitacionService;
    }

    @GetMapping
    @Operation(summary = "Listar habitaciones", description = "Se puede filtrar por categoría con ?categoriaId=")
    public List<Habitacion> listar(@RequestParam(required = false) Long categoriaId) {
        return habitacionService.listar(categoriaId);
    }

    @GetMapping("/disponibles")
    @Operation(summary = "Habitaciones libres en un rango de fechas",
            description = "Ejemplo: ?checkIn=2026-12-10&checkOut=2026-12-12")
    public List<Habitacion> disponibles(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return habitacionService.disponibles(checkIn, checkOut);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una habitación")
    public Habitacion obtener(@PathVariable Long id) {
        return habitacionService.obtener(id);
    }

    @PostMapping
    @Operation(summary = "Crear habitación (ADMIN)")
    public ResponseEntity<Habitacion> crear(@Valid @RequestBody HabitacionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(habitacionService.crear(req));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar habitación (ADMIN)")
    public Habitacion actualizar(@PathVariable Long id, @Valid @RequestBody HabitacionRequest req) {
        return habitacionService.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar habitación (ADMIN)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        habitacionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
