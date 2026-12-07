package operacion_cero.demo.excepcion;

/** Faltan datos o tienen un formato incorrecto. Se responde 400. */
public class SolicitudInvalidaException extends RuntimeException {
    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
