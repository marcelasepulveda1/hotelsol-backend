package cl.hotelsol.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** Datos que envía el frontend al confirmar una reserva (checkout). */
public record ReservaRequest(
        @NotNull(message = "La habitación es obligatoria") Long habitacionId,
        @NotBlank(message = "El nombre del huésped es obligatorio") @Size(max = 100) String huesped,
        @NotNull(message = "La fecha de check-in es obligatoria") LocalDate checkIn,
        @NotNull(message = "La fecha de check-out es obligatoria") LocalDate checkOut,
        @Valid List<ServicioItem> servicios) {

    public record ServicioItem(
            @NotNull(message = "El servicio es obligatorio") Long servicioId,
            @NotNull @Min(value = 1, message = "La cantidad debe ser al menos 1") Integer cantidad) {
    }
}
