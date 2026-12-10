package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.Mutacion;
import operacion_cero.demo.modelos.Partida;

/**
 * Convierte lo que pasó en el día en puntos (ADN) y cobra las mutaciones.
 *
 *  - Muertes:          1 punto cada MUERTES_POR_PUNTO muertes
 *  - Contagios:        1 punto cada INFECTADOS_POR_PUNTO nuevos infectados (para que al inicio, sin muertes, también se gane algo)
 *  - Ciudad nueva:     PUNTOS_POR_CIUDAD por cada ciudad que se infecta por primera vez
 *  - Ciudad arrasada:  PUNTOS_POR_CIUDAD_ARRASADA cuando una ciudad se queda sin sanos
 *
 * Las fracciones se guardan en EstadoJuego.puntosParciales para no perderlas entre días.
 */
public class SistemaPuntos {

    // --- Balance (ajustar aquí) ---
    // Los puntos son escasos a propósito: en una partida no alcanza para comprar las 15 mutaciones,
    // así que el jugador tiene que escoger qué camino evolutivo seguir.
    static final int PUNTOS_INICIALES     = 10;
    static final int MUERTES_POR_PUNTO    = 300_000;
    static final int INFECTADOS_POR_PUNTO = 600_000;
    static final int PUNTOS_POR_CIUDAD    = 1;
    public static final int PUNTOS_POR_CIUDAD_ARRASADA = 4;

    public void iniciar(Partida partida) {
        partida.setPuntos(PUNTOS_INICIALES);
    }

    /** Suma a la partida los puntos ganados hoy y los devuelve. */
    public int otorgar(EstadoJuego e, MotorPropagacion.Propagacion hoy) {
        double ganados = e.getPuntosParciales()
                + hoy.nuevasMuertes() / (double) MUERTES_POR_PUNTO
                + hoy.nuevosInfectados() / (double) INFECTADOS_POR_PUNTO
                + hoy.ciudadesNuevas().size() * PUNTOS_POR_CIUDAD
                + hoy.ciudadesArrasadas().size() * PUNTOS_POR_CIUDAD_ARRASADA;

        int enteros = (int) Math.floor(ganados);
        e.setPuntosParciales(ganados - enteros);

        Partida p = e.getPartida();
        p.setPuntos(p.getPuntos() + enteros);
        return enteros;
    }

    /**
     * Devuelve null si se puede comprar, o el motivo por el que no.
     * Cris debe pasar sólo mutaciones del agente de la enfermedad (filtrar en la consulta).
     */
    public String motivoNoComprable(EstadoJuego e, Mutacion m) {
        if (e.tieneMutacion(m.getId())) return "Ya tienes esta mutación";
        if (m.getRequiere() != null && !e.tieneMutacion(m.getRequiere().getId())) {
            return "Primero necesitas la mutación previa";
        }
        if (e.getPartida().getPuntos() < m.getCosto()) return "Puntos insuficientes";
        return null;
    }

    /**
     * Cobra la mutación y la activa. Después Cris guarda un MutacionAdquirida
     * (enfermedad, mutacion, partida.dia) y actualiza partida.puntos en Postgres.
     */
    public void comprar(EstadoJuego e, Mutacion m) {
        String motivo = motivoNoComprable(e, m);
        if (motivo != null) throw new IllegalStateException(motivo);

        Partida p = e.getPartida();
        p.setPuntos(p.getPuntos() - m.getCosto());
        e.getMutaciones().add(m);
    }
}
