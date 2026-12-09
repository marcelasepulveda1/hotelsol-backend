package cl.hotelsol.backend.controller;

import cl.hotelsol.backend.dto.CancelacionRequest;
import cl.hotelsol.backend.dto.EstadoRequest;
import cl.hotelsol.backend.dto.ReservaRequest;
import cl.hotelsol.backend.dto.ReservaResponse;
import cl.hotelsol.backend.service.ReservaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservas")
@Tag(name = "Reservas", description = "Órdenes/boletas del hotel")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    @Operation(summary = "Listar todas las reservas (ADMIN, VENDEDOR)")
    public List<ReservaResponse> listar() {
        return reservaService.listar();
    }

    @GetMapping("/mis-reservas")
    @Operation(summary = "Reservas del usuario autenticado")
    public List<ReservaResponse> misReservas(Authentication auth) {
        return reservaService.listarDeUsuario(auth.getName());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una reserva (ADMIN, VENDEDOR)")
    public ReservaResponse obtener(@PathVariable Long id) {
        return reservaService.obtener(id);
    }

    @PostMapping
    @Operation(summary = "Crear reserva (CLIENTE, ADMIN)",
            description = "Valida fechas y disponibilidad (sin sobreventa) y calcula el total en el servidor.")
    public ResponseEntity<ReservaResponse> crear(@Valid @RequestBody ReservaRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.crear(req, auth.getName()));
    }

    @PutMapping("/{id}/estado")
    @Operation(summary = "Cambiar el estado de una reserva (ADMIN)",
            description = "RESERVADO, CHECK_IN, HOSPEDADO, CHECK_OUT o CANCELADO")
    public ReservaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest req) {
        return reservaService.cambiarEstado(id, req.estado());
    }

    @PutMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar una reserva y solicitar la devolución (CLIENTE dueño o ADMIN)",
            description = "Solo reservas en estado RESERVADO. Devuelve el 100% con 2 o más días de anticipación al check-in; si no, el 50%.")
    public ReservaResponse cancelar(@PathVariable Long id,
                                    @Valid @RequestBody(required = false) CancelacionRequest req,
                                    Authentication auth) {
        boolean esAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return reservaService.cancelar(id, auth.getName(), esAdmin, req == null ? null : req.motivo());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar reserva (ADMIN)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        reservaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
