package cl.hotelsol.backend.dto;

/** Respuesta del login: los dos tokens y los datos básicos del usuario. */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tipo,
        long expiraEnSegundos,
        UsuarioResponse usuario) {
}
