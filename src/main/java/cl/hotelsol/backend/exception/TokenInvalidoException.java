package cl.hotelsol.backend.exception;

/** Refresh token inválido, vencido o de un usuario desactivado → HTTP 401. */
public class TokenInvalidoException extends RuntimeException {
    public TokenInvalidoException(String mensaje) {
        super(mensaje);
    }
}
