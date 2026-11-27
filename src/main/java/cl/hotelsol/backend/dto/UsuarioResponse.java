package cl.hotelsol.backend.dto;

import cl.hotelsol.backend.model.Rol;
import cl.hotelsol.backend.model.Usuario;

/** Datos del usuario que se envían al frontend (sin la contraseña). */
public record UsuarioResponse(Long id, String nombre, String correo, Rol rol, boolean activo) {

    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getRol(), u.isActivo());
    }
}
