package cl.hotelsol.backend.dto;

import java.time.LocalDateTime;
import java.util.Map;

/** Formato único de los errores que devuelve la API. */
public record ErrorResponse(LocalDateTime fecha, int status, String error, String mensaje,
                            Map<String, String> campos) {

    public static ErrorResponse de(int status, String error, String mensaje) {
        return new ErrorResponse(LocalDateTime.now(), status, error, mensaje, null);
    }
}
