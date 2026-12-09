package cl.hotelsol.backend.controller;

import cl.hotelsol.backend.dto.ReporteVentasResponse;
import cl.hotelsol.backend.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "Reportes", description = "Reporte de ventas del hotel (solo ADMIN)")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/ventas")
    @Operation(summary = "Reporte de ventas (ADMIN)",
            description = "Total vendido, devoluciones, ingreso neto, ticket promedio y ventas por mes, por habitación y por servicio.")
    public ReporteVentasResponse ventas() {
        return reporteService.ventas();
    }
}
