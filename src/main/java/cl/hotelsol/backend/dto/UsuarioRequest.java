package cl.hotelsol.backend.dto;

import cl.hotelsol.backend.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Usado por el administrador para crear o editar usuarios. La clave es opcional al editar. */
public record UsuarioRequest(
        @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
        @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo inválido") String correo,
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String clave,
        @NotNull(message = "El rol es obligatorio") Rol rol,
        Boolean activo) {
}
