package cl.hotelsol.backend.controller;

import cl.hotelsol.backend.model.Servicio;
import cl.hotelsol.backend.service.ServicioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/servicios")
@Tag(name = "Servicios", description = "Servicios adicionales (público: GET; ADMIN: crear, editar, eliminar)")
public class ServicioController {

    private final ServicioService servicioService;

    public ServicioController(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @GetMapping
    @Operation(summary = "Listar servicios")
    public List<Servicio> listar() {
        return servicioService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un servicio")
    public Servicio obtener(@PathVariable Long id) {
        return servicioService.obtener(id);
    }

    @PostMapping
    @Operation(summary = "Crear servicio (ADMIN)")
    public ResponseEntity<Servicio> crear(@Valid @RequestBody Servicio servicio) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicioService.crear(servicio));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar servicio (ADMIN)")
    public Servicio actualizar(@PathVariable Long id, @Valid @RequestBody Servicio servicio) {
        return servicioService.actualizar(id, servicio);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar servicio (ADMIN)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        servicioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
