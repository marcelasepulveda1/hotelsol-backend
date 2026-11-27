package cl.hotelsol.backend.exception;

/** Se lanza cuando se rompe una regla del negocio (fechas, disponibilidad, duplicados) → HTTP 400/409. */
public class ReglaNegocioException extends RuntimeException {

    private final boolean conflicto;

    public ReglaNegocioException(String mensaje) {
        this(mensaje, false);
    }

    public ReglaNegocioException(String mensaje, boolean conflicto) {
        super(mensaje);
        this.conflicto = conflicto;
    }

    public boolean isConflicto() {
        return conflicto;
    }
}
