package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.EstadoCiudad;
import operacion_cero.demo.modelos.EventoPartida;
import operacion_cero.demo.modelos.Partida;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Francia reacciona sola cada día:
 *  1. Sube el nivel de alerta según el % de población afectada.
 *  2. Investiga la cura (más rápido cuanto mayor es la alerta).
 *  3. Pone en cuarentena las ciudades muy contagiadas y cierra sus rutas.
 *
 * Devuelve los EventoPartida del día para que Cris los guarde y el frontend los muestre.
 */
public class RespuestaDelPais {

    // --- Balance (ajustar aquí) ---
    // % de la población total afectada (infectados + muertos) para cada nivel de alerta
    static final double[] UMBRALES_ALERTA = {0.01, 2.0, 15.0};
    static final double VELOCIDAD_CURA     = 1.0;  // % de cura por día y por nivel de alerta
    static final int    NIVEL_CONTAGIO_CIERRE = 20; // una ciudad con >= 20% afectada se cierra
    static final int    ALERTA_PARA_CERRAR = 2;

    public List<EventoPartida> reaccionar(EstadoJuego e) {
        List<EventoPartida> eventos = new ArrayList<>();
        Partida partida = e.getPartida();

        // 1) Nivel de alerta (sólo sube, nunca baja)
        double pctAfectado = (e.totalInfectados() + e.totalMuertos()) * 100.0 / e.poblacionTotal();
        int nuevoNivel = 0;
        for (double umbral : UMBRALES_ALERTA) {
            if (pctAfectado >= umbral) nuevoNivel++;
        }
        if (nuevoNivel > e.getNivelAlerta()) {
            e.setNivelAlerta(nuevoNivel);
            eventos.add(evento(partida, "alerta_sube",
                    "Francia sube la alerta sanitaria a nivel " + nuevoNivel + " de 3."));
        }

        // 2) Investigación de la cura
        if (e.getNivelAlerta() >= 1 && e.getProgresoCura() < 100) {
            int mutResistencia = e.contarMutaciones("resistencia");
            double avance = VELOCIDAD_CURA * e.getNivelAlerta()
                    * MotorPropagacion.factorResistencia(e.getAgente(), mutResistencia);
            double antes = e.getProgresoCura();
            double despues = Math.min(100, antes + avance);
            e.setProgresoCura(despues);

            // Aviso cada vez que cruza 25%, 50%, 75% o 100%
            for (int hito = 25; hito <= 100; hito += 25) {
                if (antes < hito && despues >= hito) {
                    eventos.add(evento(partida, "cura_avanza",
                            "La investigación de la cura llega al " + hito + "%."));
                }
            }
        }

        // 3) Cuarentenas: cierra la ciudad y todas sus rutas
        if (e.getNivelAlerta() >= ALERTA_PARA_CERRAR) {
            for (EstadoCiudad ec : e.getCiudades()) {
                if (Boolean.TRUE.equals(ec.getCerrada())) continue;
                if (ec.getNivelContagio() < NIVEL_CONTAGIO_CIERRE) continue;

                ec.setCerrada(true);
                int id = ec.getCiudad().getId();
                for (int vecino : e.vecinosDe(id)) e.cerrarRuta(id, vecino);
                eventos.add(evento(partida, "cierre_ruta",
                        ec.getCiudad().getNombre() + " entra en cuarentena y cierra todas sus rutas."));
            }
        }

        return eventos;
    }

    static EventoPartida evento(Partida partida, String tipo, String descripcion) {
        return new EventoPartida(null, partida, partida.getDia(), tipo, descripcion, LocalDateTime.now());
    }
}
