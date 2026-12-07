package operacion_cero.demo.excepcion;

/** No existe lo que se pidió (partida, mutación, ciudad…). Se responde 404. */
public class NoEncontradoException extends RuntimeException {
    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
