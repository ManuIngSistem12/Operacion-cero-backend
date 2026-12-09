package operacion_cero.demo.excepcion;

/** La petición es válida pero las reglas del juego no la permiten (puntos insuficientes, partida terminada…). Se responde 409. */
public class ReglaJuegoException extends RuntimeException {
    public ReglaJuegoException(String mensaje) {
        super(mensaje);
    }
}
