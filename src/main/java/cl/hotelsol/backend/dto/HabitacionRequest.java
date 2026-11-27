package cl.hotelsol.backend.dto;

import jakarta.validation.constraints.*;

public record HabitacionRequest(
        @NotBlank(message = "El código es obligatorio")
        @Pattern(regexp = "HB\\d{3}", message = "El código debe tener el formato HB000") String codigo,
        @Size(max = 255) String descripcion,
        @NotNull(message = "La capacidad es obligatoria") @Min(1) @Max(10) Integer capacidad,
        @NotNull(message = "El precio es obligatorio") @Min(value = 1, message = "El precio debe ser mayor a 0") Integer precio,
        @Pattern(regexp = "Disponible|Mantención", message = "El estado debe ser Disponible o Mantención") String estado,
        Boolean oferta,
        @NotNull(message = "La categoría es obligatoria") Long categoriaId) {
}
