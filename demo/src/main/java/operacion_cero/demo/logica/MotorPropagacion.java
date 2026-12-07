package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.Ciudad;
import operacion_cero.demo.modelos.EstadoCiudad;
import operacion_cero.demo.modelos.EventoPartida;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Avanza la enfermedad UN día:
 *  1. Dentro de cada ciudad: nuevos contagios, muertes y recuperados.
 *  2. Entre ciudades: la enfermedad salta por las rutas según su flujo (abierta 100 %, restringida 30 %,
 *     casi cerrada 10 %) y el tipo de ruta.
 *  3. Rebrotes en ciudades limpias si la enfermedad tiene una mutación latente.
 *
 * Todas las constantes están arriba para ajustar el balance sin tocar la lógica.
 */
public class MotorPropagacion {

    // --- Balance (ajustar aquí) ---
    static final double ESCALA_CONTAGIO     = 0.6;   // fracción máx. de contagios por infectado y día
    static final double ESCALA_LETALIDAD    = 0.06;  // fracción máx. de infectados que mueren por día
    static final double RECUPERACION_BASE   = 0.01;  // se recupera 1 % de infectados al día sin cura
    static final double RECUPERACION_CURA   = 0.06;  // extra cuando la cura está al 100 %
    static final double FACTOR_CUARENTENA   = 0.5;   // una ciudad en cuarentena contagia a la mitad
    static final int    UMBRAL_SALTO        = 50;    // infectados mínimos para saltar a otra ciudad
    static final double PROB_SALTO_BASE     = 0.2;   // probabilidad de salto por ruta abierta y día
    static final double PROB_SALTO_MAX      = 0.6;
    static final double PROB_REBROTE        = 0.04;  // por ciudad limpia y día, con mutación latente
    static final double SANOS_RESIDUALES    = 0.005; // si queda menos del 0,5 % sano en una ciudad con
                                                     // infectados, ese resto ya no puede esconderse
    static final int    INFECTADOS_INICIALES = 10;

    private final Random random;

    public MotorPropagacion(Random random) {
        this.random = random;
    }

    /** Un salto de la enfermedad de una ciudad a otra (para la cadena de contagio en Neo4j). */
    public record Contagio(int origenId, int destinoId, String tipoRuta) { }

    /** Resumen de lo que pasó hoy; lo usan SistemaPuntos, RespuestaDelPais y GameLoop. */
    public record Propagacion(long nuevosInfectados, long nuevasMuertes, long nuevosRecuperados,
                              List<String> ciudadesNuevas, List<Contagio> contagios,
                              List<String> ciudadesArrasadas, List<EventoPartida> eventos) { }

    public Propagacion propagarDia(EstadoJuego e, EfectosMutaciones ef, RespuestaDelPais.ModificadoresDia mod) {
        AgenteJuego agente = e.getAgente();
        long totalNuevos = 0, totalMuertes = 0, totalRecuperados = 0;
        List<EventoPartida> eventos = new ArrayList<>();
        LocalDateTime ahora = LocalDateTime.now();

        Set<Integer> conSanosAntes = new HashSet<>();
        for (EstadoCiudad ec : e.getCiudades()) {
            if (EstadoJuego.sanos(ec) > 0) conSanosAntes.add(ec.getCiudad().getId());
        }

        // 1) Evolución dentro de cada ciudad
        for (EstadoCiudad ec : e.getCiudades()) {
            long infectados = ec.getInfectados();
            if (infectados <= 0) continue;

            Ciudad c = ec.getCiudad();
            long vivos = Math.max(1, c.getPoblacion() - ec.getMuertos());
            long sanos = EstadoJuego.sanos(ec);

            // Contagios
            double tasaContagio = agente.getInfectividadBase() / 100.0
                    * factorPropagacion(agente, c, ef)
                    * ESCALA_CONTAGIO
                    * ef.getContagio()
                    * mod.factorContagio();
            if (c.getHigiene() != null && c.getHigiene() < 3) tasaContagio *= 1 + ef.getAguaSucia();
            boolean cuarentena = Boolean.TRUE.equals(ec.getCerrada())
                    && !mod.ciudadesDesobedientes().contains(c.getId());
            if (cuarentena) tasaContagio *= FACTOR_CUARENTENA;
            long nuevos = Math.min(sanos, redondeoAleatorio(infectados * tasaContagio * sanos / (double) vivos));
            if (sanos <= c.getPoblacion() * SANOS_RESIDUALES) nuevos = sanos;

            // Muertes
            double tasaMuerte = agente.getLetalidadBase() / 100.0
                    * agente.factorLetalidad(c.getSalud(), c.getAltitud())
                    * ESCALA_LETALIDAD
                    * ef.getLetalidad();
            long muertes = Math.min(infectados, redondeoAleatorio(infectados * tasaMuerte));

            // Recuperados: crece con la cura, la resistencia del agente lo frena
            double tasaRecuperacion = (RECUPERACION_BASE + RECUPERACION_CURA * e.getProgresoCura() / 100.0)
                    * factorResistencia(agente, ef);
            long recuperados = Math.min(infectados - muertes, redondeoAleatorio(infectados * tasaRecuperacion));

            ec.setInfectados((int) (infectados + nuevos - muertes - recuperados));
            ec.setMuertos((int) (ec.getMuertos() + muertes));
            ec.setRecuperados((int) (ec.getRecuperados() + recuperados));

            totalNuevos += nuevos;
            totalMuertes += muertes;
            totalRecuperados += recuperados;
        }

        // 2) Saltos entre ciudades por las rutas, según su flujo
        List<String> ciudadesNuevas = new ArrayList<>();
        List<Contagio> contagios = new ArrayList<>();
        Set<Integer> recienInfectadas = new HashSet<>();
        for (Ruta ruta : e.getRutas()) {
            for (int sentido = 0; sentido < 2; sentido++) {
                int origenId = sentido == 0 ? ruta.getOrigenId() : ruta.getDestinoId();
                int destinoId = ruta.otroExtremo(origenId);
                EstadoCiudad origen = e.buscarCiudad(origenId);
                EstadoCiudad destino = e.buscarCiudad(destinoId);
                if (origen == null || destino == null) continue;
                if (origen.getInfectados() < UMBRAL_SALTO || recienInfectadas.contains(origenId)) continue;
                if (destino.getInfectados() > 0 || destino.getMuertos() > 0) continue;   // ya tocada

                double proporcion = origen.getInfectados() / (double) origen.getCiudad().getPoblacion();
                double probSalto = Math.min(PROB_SALTO_MAX, PROB_SALTO_BASE + proporcion)
                        * ruta.getFlujo() / 100.0
                        * ruta.factorViaje()
                        * mod.factorViajes();

                if (random.nextDouble() < probSalto) {
                    long llegan = Math.max(1, Math.round(origen.getInfectados() * 0.001 * ruta.getFlujo() / 100.0));
                    destino.setInfectados((int) llegan);
                    recienInfectadas.add(destinoId);
                    ciudadesNuevas.add(destino.getCiudad().getNombre());
                    contagios.add(new Contagio(origenId, destinoId, ruta.getTipo()));
                    totalNuevos += llegan;
                }
            }
        }

        // 3) Rebrotes: con una mutación latente, una ciudad que ya estaba limpia se vuelve a infectar
        if (ef.isLatente()) {
            for (EstadoCiudad ec : e.getCiudades()) {
                boolean limpia = ec.getInfectados() == 0 && ec.getMuertos() + ec.getRecuperados() > 0;
                if (limpia && EstadoJuego.sanos(ec) > 0 && random.nextDouble() < PROB_REBROTE) {
                    ec.setInfectados(INFECTADOS_INICIALES);
                    totalNuevos += INFECTADOS_INICIALES;
                    eventos.add(RespuestaDelPais.evento(e.getPartida(), "rebrote",
                            "Rebrote en " + ec.getCiudad().getNombre()
                                    + ": la enfermedad latente despertó en una ciudad que ya estaba limpia."));
                }
            }
        }

        // 4) Ciudades arrasadas hoy (se quedaron sin sanos) y nivel de contagio (0-100) para el mapa
        List<String> arrasadas = new ArrayList<>();
        for (EstadoCiudad ec : e.getCiudades()) {
            if (conSanosAntes.contains(ec.getCiudad().getId()) && EstadoJuego.sanos(ec) == 0) {
                arrasadas.add(ec.getCiudad().getNombre());
            }
            ec.setNivelContagio((int) Math.min(100, Math.round(EstadoJuego.porcentajeAfectado(ec))));
            ec.setActualizadoEn(ahora);
        }

        return new Propagacion(totalNuevos, totalMuertes, totalRecuperados, ciudadesNuevas, contagios,
                arrasadas, eventos);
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

    private double factorPropagacion(AgenteJuego agente, Ciudad c, EfectosMutaciones ef) {
        int densidad = c.getDensidad() == null ? 0 : c.getDensidad();
        int altitud = c.getAltitud();
        if (ef.isIgnoraAltitud()) altitud = Math.min(altitud, 150);   // la montaña deja de frenarlo
        return agente.factorPropagacion(c.getClima(), c.getHumedad(), densidad,
                c.getHigiene(), c.getSalud(), altitud);
    }

    /** 1.0 = sin resistencia; baja con la resistencia base del agente y con las mutaciones de resistencia. */
    static double factorResistencia(AgenteJuego agente, EfectosMutaciones ef) {
        double f = 1.0 - agente.getResistenciaBase() / 200.0 - ef.getResistencia();
        return Math.max(0.3, f);
    }

    /**
     * Redondea 2.3 a 2 (70 %) o 3 (30 %). Así una ciudad con 1 infectado y tasa 0.3
     * no se queda congelada en 0 nuevos contagios para siempre.
     */
    private long redondeoAleatorio(double x) {
        long base = (long) Math.floor(x);
        return base + (random.nextDouble() < (x - base) ? 1 : 0);
    }
}
