package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.Ciudad;
import operacion_cero.demo.modelos.EstadoCiudad;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Avanza la enfermedad UN día:
 *  1. Dentro de cada ciudad: nuevos contagios, muertes y recuperados.
 *  2. Entre ciudades: la enfermedad salta por las rutas abiertas (grafo de Neo4j).
 *
 * Todas las constantes están arriba para ajustar el balance sin tocar la lógica.
 */
public class MotorPropagacion {

    // --- Balance (ajustar aquí) ---
    static final double ESCALA_CONTAGIO     = 0.5;   // fracción máx. de contagios por infectado y día
    static final double ESCALA_LETALIDAD    = 0.07;  // fracción máx. de infectados que mueren por día
    static final double RECUPERACION_BASE   = 0.01;  // se recupera 1% de infectados al día sin cura
    static final double RECUPERACION_CURA   = 0.15;  // extra cuando la cura está al 100%
    static final double BONO_POR_MUTACION   = 0.15;  // +15% por cada mutación de la clase
    static final double FACTOR_CUARENTENA   = 0.4;   // una ciudad cerrada contagia al 40%
    static final int    UMBRAL_SALTO        = 50;    // infectados mínimos para saltar a otra ciudad
    static final double PROB_SALTO_BASE     = 0.15;  // probabilidad mínima de salto por ruta y día
    static final double PROB_SALTO_MAX      = 0.6;
    static final int    INFECTADOS_INICIALES = 10;

    private final Random random;

    public MotorPropagacion(Random random) {
        this.random = random;
    }

    /** Resumen de lo que pasó hoy; lo usan SistemaPuntos y GameLoop. */
    public record Propagacion(long nuevosInfectados, long nuevasMuertes,
                              long nuevosRecuperados, List<String> ciudadesNuevas) { }

    public Propagacion propagarDia(EstadoJuego e) {
        AgenteJuego agente = e.getAgente();
        int mutInfeccion   = e.contarMutaciones("infeccion");
        int mutLetalidad   = e.contarMutaciones("letalidad");
        int mutResistencia = e.contarMutaciones("resistencia");

        long totalNuevos = 0, totalMuertes = 0, totalRecuperados = 0;
        LocalDateTime ahora = LocalDateTime.now();

        // 1) Evolución dentro de cada ciudad
        for (EstadoCiudad ec : e.getCiudades()) {
            long infectados = ec.getInfectados();
            if (infectados <= 0) continue;

            Ciudad c = ec.getCiudad();
            long poblacion = c.getPoblacion();
            long sanos = Math.max(0, poblacion - infectados - ec.getMuertos() - ec.getRecuperados());

            // Contagios
            double tasaContagio = agente.getInfectividadBase() / 100.0
                    * factorPropagacion(agente, c)
                    * ESCALA_CONTAGIO
                    * (1 + BONO_POR_MUTACION * mutInfeccion);
            if (Boolean.TRUE.equals(ec.getCerrada())) tasaContagio *= FACTOR_CUARENTENA;
            long nuevos = Math.min(sanos, redondeoAleatorio(infectados * tasaContagio * sanos / (double) poblacion));

            // Muertes
            double tasaMuerte = agente.getLetalidadBase() / 100.0
                    * agente.factorLetalidad(c.getSalud(), c.getAltitud())
                    * ESCALA_LETALIDAD
                    * (1 + BONO_POR_MUTACION * mutLetalidad);
            long muertes = Math.min(infectados, redondeoAleatorio(infectados * tasaMuerte));

            // Recuperados: crece con la cura, la resistencia del agente lo frena
            double tasaRecuperacion = (RECUPERACION_BASE + RECUPERACION_CURA * e.getProgresoCura() / 100.0)
                    * factorResistencia(agente, mutResistencia);
            long recuperados = Math.min(infectados - muertes, redondeoAleatorio(infectados * tasaRecuperacion));

            ec.setInfectados((int) (infectados + nuevos - muertes - recuperados));
            ec.setMuertos((int) (ec.getMuertos() + muertes));
            ec.setRecuperados((int) (ec.getRecuperados() + recuperados));

            totalNuevos += nuevos;
            totalMuertes += muertes;
            totalRecuperados += recuperados;
        }

        // 2) Saltos entre ciudades por las rutas abiertas
        List<String> ciudadesNuevas = new ArrayList<>();
        List<EstadoCiudad> recienInfectadas = new ArrayList<>();
        for (EstadoCiudad origen : e.getCiudades()) {
            if (origen.getInfectados() < UMBRAL_SALTO) continue;
            if (Boolean.TRUE.equals(origen.getCerrada())) continue;
            if (recienInfectadas.contains(origen)) continue;   // no salta el mismo día que llega

            int origenId = origen.getCiudad().getId();
            double proporcion = origen.getInfectados() / (double) origen.getCiudad().getPoblacion();
            double probSalto = Math.min(PROB_SALTO_MAX, PROB_SALTO_BASE + proporcion);

            for (int vecinoId : e.vecinosDe(origenId)) {
                EstadoCiudad destino = e.buscarCiudad(vecinoId);
                if (destino == null || !e.rutaAbierta(origenId, vecinoId)) continue;
                if (Boolean.TRUE.equals(destino.getCerrada())) continue;
                if (destino.getInfectados() > 0 || destino.getMuertos() > 0) continue; // ya tocada

                if (random.nextDouble() < probSalto) {
                    long llegan = Math.max(1, Math.round(origen.getInfectados() * 0.001));
                    destino.setInfectados((int) llegan);
                    recienInfectadas.add(destino);
                    ciudadesNuevas.add(destino.getCiudad().getNombre());
                    totalNuevos += llegan;
                }
            }
        }

        // 3) Nivel de contagio (0-100) para el mapa del frontend
        for (EstadoCiudad ec : e.getCiudades()) {
            long poblacion = ec.getCiudad().getPoblacion();
            int nivel = (int) Math.min(100, (ec.getInfectados() + ec.getMuertos()) * 100L / poblacion);
            ec.setNivelContagio(nivel);
            ec.setActualizadoEn(ahora);
        }

        return new Propagacion(totalNuevos, totalMuertes, totalRecuperados, ciudadesNuevas);
    }

    /** Pone los infectados iniciales en la ciudad que eligió el jugador. */
    public void infectarCiudadInicial(EstadoJuego e, int ciudadId) {
        EstadoCiudad ec = e.buscarCiudad(ciudadId);
        if (ec == null) throw new IllegalArgumentException("No existe la ciudad " + ciudadId);
        ec.setInfectados(INFECTADOS_INICIALES);
        ec.setNivelContagio(0);
        ec.setActualizadoEn(LocalDateTime.now());
    }

    // ---------- Auxiliares ----------

    private double factorPropagacion(AgenteJuego agente, Ciudad c) {
        int densidad = c.getDensidad() == null ? 0 : c.getDensidad();
        return agente.factorPropagacion(c.getClima(), c.getHumedad(), densidad,
                c.getHigiene(), c.getSalud(), c.getAltitud());
    }

    /** 1.0 = sin resistencia; baja con la resistencia base y las mutaciones de resistencia. */
    static double factorResistencia(AgenteJuego agente, int mutResistencia) {
        double f = 1.0 - agente.getResistenciaBase() / 200.0 - 0.05 * mutResistencia;
        return Math.max(0.1, f);
    }

    /**
     * Redondea 2.3 a 2 (70%) o 3 (30%). Así una ciudad con 1 infectado y tasa 0.3
     * no se queda congelada en 0 nuevos contagios para siempre.
     */
    private long redondeoAleatorio(double x) {
        long base = (long) Math.floor(x);
        return base + (random.nextDouble() < (x - base) ? 1 : 0);
    }
}
