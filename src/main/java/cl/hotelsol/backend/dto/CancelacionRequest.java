package cl.hotelsol.backend.dto;

import jakarta.validation.constraints.Size;

/** Datos para cancelar una reserva y pedir la devolución (el motivo es opcional). */
public record CancelacionRequest(@Size(max = 200, message = "El motivo puede tener máximo 200 caracteres") String motivo) {
}
