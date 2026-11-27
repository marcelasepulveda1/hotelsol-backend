package cl.hotelsol.backend.dto;

import cl.hotelsol.backend.model.EstadoReserva;
import jakarta.validation.constraints.NotNull;

public record EstadoRequest(@NotNull(message = "El estado es obligatorio") EstadoReserva estado) {
}
