package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.Ciudad;
import operacion_cero.demo.modelos.EstadoCiudad;
import operacion_cero.demo.modelos.EventoPartida;
import operacion_cero.demo.modelos.Partida;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Francia reacciona sola, según la enfermedad que tiene enfrente y con algo de azar.
 *
 * ANTES de propagar (prepararDia):
 *  - Medida sanitaria según el agente (desde la alerta 2): tapabocas, cloración, desinfección o fumigación.
 *  - Eventos aleatorios: vacaciones, partido de fútbol, ola de frío o de calor, huelga de transporte.
 *  - Ciudades que desobedecen la cuarentena ese día.
 *
 * DESPUÉS de propagar (reaccionar):
 *  1. Nivel de alerta: normal -> vigilancia -> alerta -> emergencia. Una enfermedad letal asusta más,
 *     y los portadores asintomáticos retrasan la detección.
 *  2. Cura: avanza según la alerta, la resistencia del agente, las muertes y el azar (puede retroceder).
 *  3. Cuarentenas internas en las ciudades más golpeadas (París y las de mejor salud reaccionan antes).
 *  4. Rutas: restricción GRADUAL (abierta -> restringida -> casi cerrada), primero vuelos y puertos,
 *     luego TGV y al final autopistas. Las medidas a veces fallan y a veces se reabren por presión económica.
 *
 * Cada decisión genera un EventoPartida que dice qué pasó, en qué día y por qué.
 */
public class RespuestaDelPais {

    // --- Balance (ajustar aquí) ---
    // Gravedad = % afectado + 10 x % muertos. Umbrales para vigilancia, alerta y emergencia.
    static final double[] UMBRALES_ALERTA = {0.5, 4.0, 20.0};
    static final long   MUERTES_PARA_DETECTAR = 300;
    static final double VELOCIDAD_CURA      = 0.5;  // % de cura por día y por nivel de alerta (promedio)
    /**
     * Qué tan rápido investiga Francia la cura de cada agente (multiplica VELOCIDAD_CURA).
     * Calibrado simulando 300 partidas por agente con los datos reales del mapa, para que jugando
     * bien se gane ~60 % de las veces. Cada agente se propaga y mata a su ritmo, por eso cada uno
     * necesita un valor distinto (ver GameLoopTest.cadaAgenteGanaCercaDel60PorCiento).
     */
    static final Map<String, Double> CURA_POR_AGENTE = Map.of(
            "virus", 1.395, "bacteria", 4.68, "hongo", 3.385, "parasito", 5.20);
    static final double PROB_RETROCESO_CURA = 0.05;
    static final double RETROCESO_CURA      = 2.0;
    static final double REDUCCION_MEDIDA    = 0.25;  // la medida sanitaria quita un 25 % del contagio
    static final int    ALERTA_MEDIDA       = 2;
    static final int    ALERTA_CUARENTENA   = 2;
    static final double MULT_CUARENTENA     = 4.0;   // cuarentena cuando la ciudad pasa 4 veces su umbral
    static final double PROB_FALLA_MEDIDA   = 0.3;   // una restricción nueva no se cumple
    static final double PROB_REAPERTURA     = 0.06;  // una ruta restringida se reabre por presión económica
    static final double PROB_DESOBEDIENCIA  = 0.1;   // una ciudad en cuarentena no obedece hoy
    static final double PROB_EVENTO_ALEATORIO = 0.12;

    static final String[] NIVELES = {"normal", "vigilancia", "alerta", "emergencia"};
    private static final Locale ES = Locale.forLanguageTag("es-ES");

    private final Random random;

    public RespuestaDelPais(Random random) {
        this.random = random;
    }

    /** Lo que cambia la propagación de HOY por las medidas y el azar. */
    public record ModificadoresDia(double factorContagio, double factorViajes,
                                   Set<Integer> ciudadesDesobedientes, List<EventoPartida> eventos) {
        public static ModificadoresDia neutros() {
            return new ModificadoresDia(1.0, 1.0, Set.of(), new ArrayList<>());
        }
    }

    // =====================================================================
    //  Antes de propagar
    // =====================================================================

    public ModificadoresDia prepararDia(EstadoJuego e, EfectosMutaciones ef) {
        Partida p = e.getPartida();
        List<EventoPartida> eventos = new ArrayList<>();
        double contagio = factorMedida(e, ef);
        double viajes = 1.0;
        String tipo = e.getAgente().getTipo();

        // Eventos aleatorios del país
        if (p.getDia() > 3 && random.nextDouble() < PROB_EVENTO_ALEATORIO) {
            switch (random.nextInt(5)) {
                case 0 -> {
                    viajes *= 2.0;
                    eventos.add(evento(p, "evento_aleatorio",
                            "Vacaciones de verano: millones de franceses viajan por el país (viajes x2 hoy)."));
                }
                case 1 -> {
                    viajes *= 1.5;
                    contagio *= 1.1;
                    eventos.add(evento(p, "evento_aleatorio",
                            "Partido de fútbol en París: estadios llenos y trenes repletos (viajes x1,5 hoy)."));
                }
                case 2 -> {
                    double f = tipo.equals("virus") ? 1.3 : 0.9;
                    contagio *= f;
                    eventos.add(evento(p, "evento_aleatorio", "Ola de frío en Francia: "
                            + (f > 1 ? "la gente se encierra y el virus lo aprovecha (+30 % de contagio hoy)."
                                     : "el frío frena a la enfermedad (-10 % de contagio hoy).")));
                }
                case 3 -> {
                    double f = switch (tipo) {
                        case "hongo", "bacteria" -> 1.3;
                        case "parasito" -> 1.15;
                        default -> 0.85;
                    };
                    contagio *= f;
                    eventos.add(evento(p, "evento_aleatorio", "Ola de calor: "
                            + (f > 1 ? "el calor favorece a la enfermedad (+" + Math.round((f - 1) * 100) + " % de contagio hoy)."
                                     : "el calor frena al virus (-15 % de contagio hoy).")));
                }
                default -> {
                    viajes *= 0.3;
                    eventos.add(evento(p, "evento_aleatorio",
                            "Huelga de transporte: trenes y aviones paralizados (viajes al 30 % hoy)."));
                }
            }
        }

        // Ciudades que no obedecen su cuarentena hoy
        Set<Integer> desobedientes = new HashSet<>();
        for (EstadoCiudad ec : e.getCiudades()) {
            if (Boolean.TRUE.equals(ec.getCerrada()) && random.nextDouble() < PROB_DESOBEDIENCIA) {
                desobedientes.add(ec.getCiudad().getId());
                eventos.add(evento(p, "desobediencia", ec.getCiudad().getNombre()
                        + " desobedece la cuarentena: hoy sus habitantes salen como si nada."));
            }
        }

        return new ModificadoresDia(contagio, viajes, desobedientes, eventos);
    }

    /** Desde la alerta 2 el país aplica una medida contra ESTE agente; la mutación adecuada la anula. */
    static double factorMedida(EstadoJuego e, EfectosMutaciones ef) {
        if (e.getNivelAlerta() < ALERTA_MEDIDA || ef.isContraMedida()) return 1.0;
        return 1.0 - REDUCCION_MEDIDA;
    }

    static String medidaContra(String tipoAgente) {
        return switch (tipoAgente) {
            case "virus" -> "campaña de tapabocas y vacunación";
            case "bacteria" -> "cloración del agua y antibióticos";
            case "hongo" -> "desinfección de hospitales y antifúngicos";
            case "parasito" -> "fumigación contra mosquitos y control del vector";
            default -> "medidas sanitarias";
        };
    }

    // =====================================================================
    //  Después de propagar
    // =====================================================================

    public List<EventoPartida> reaccionar(EstadoJuego e, EfectosMutaciones ef) {
        List<EventoPartida> eventos = new ArrayList<>();
        actualizarAlerta(e, ef, eventos);
        avanzarCura(e, ef, eventos);
        ponerCuarentenas(e, eventos);
        restringirRutas(e, eventos);
        return eventos;
    }

    // ---------- 1) Alerta ----------

    private void actualizarAlerta(EstadoJuego e, EfectosMutaciones ef, List<EventoPartida> eventos) {
        long poblacion = e.poblacionTotal();
        long infectados = e.totalInfectados();
        long muertos = e.totalMuertos();
        double pctAfectado = (infectados + muertos) * 100.0 / poblacion;
        double pctMuertos = muertos * 100.0 / poblacion;
        double gravedad = pctAfectado + 10 * pctMuertos;   // una enfermedad que mata asusta más

        int nivel = 0;
        boolean detectada = gravedad >= UMBRALES_ALERTA[0] * ef.getDeteccion()
                || muertos >= MUERTES_PARA_DETECTAR * ef.getDeteccion();
        if (detectada) {
            nivel = 1;
            if (gravedad >= UMBRALES_ALERTA[1]) nivel = 2;
            if (gravedad >= UMBRALES_ALERTA[2]) nivel = 3;
        }
        if (nivel <= e.getNivelAlerta()) return;   // la alerta nunca baja

        int antes = e.getNivelAlerta();
        e.setNivelAlerta(nivel);
        String texto = "Francia pasa a " + NIVELES[nivel].toUpperCase() + " (nivel " + nivel + " de 3): "
                + num(infectados) + " infectados en " + e.ciudadesInfectadas() + " ciudades y "
                + num(muertos) + " muertos.";
        if (antes < ALERTA_MEDIDA && nivel >= ALERTA_MEDIDA) {
            String medida = medidaContra(e.getAgente().getTipo());
            texto += ef.isContraMedida()
                    ? " Lanza " + medida + ", pero la enfermedad ya es resistente: no sirve."
                    : " Lanza " + medida + " (-" + Math.round(REDUCCION_MEDIDA * 100) + " % de contagio).";
        }
        eventos.add(evento(e.getPartida(), "alerta_sube", texto));
    }

    // ---------- 2) Cura ----------

    private void avanzarCura(EstadoJuego e, EfectosMutaciones ef, List<EventoPartida> eventos) {
        if (e.getNivelAlerta() < 1 || e.getProgresoCura() >= 100) return;
        Partida p = e.getPartida();
        double antes = e.getProgresoCura();

        if (random.nextDouble() < PROB_RETROCESO_CURA) {
            double despues = Math.max(0, antes - RETROCESO_CURA);
            e.setProgresoCura(despues);
            eventos.add(evento(p, "cura_retrocede", "Un ensayo clínico de la cura fracasa: retrocede del "
                    + pct(antes) + " % al " + pct(despues) + " %."));
            return;
        }

        double pctMuertos = e.totalMuertos() * 100.0 / e.poblacionTotal();
        double avance = VELOCIDAD_CURA * e.getNivelAlerta()
                * CURA_POR_AGENTE.getOrDefault(e.getAgente().getTipo(), 1.0)
                * MotorPropagacion.factorResistencia(e.getAgente(), ef)   // agentes resistentes cuestan más
                * ef.getCura()                                               // mutaciones que frenan la cura
                * (1 + Math.min(1.0, pctMuertos / 10))                       // más muertes, más inversión
                * (0.6 + 0.8 * random.nextDouble());                        // avances y tropiezos
        double despues = Math.min(100, antes + avance);
        e.setProgresoCura(despues);

        for (int hito = 25; hito <= 100; hito += 25) {
            if (antes < hito && despues >= hito) {
                eventos.add(evento(p, "cura_avanza", "La investigación de la cura llega al " + hito
                        + " % (hoy avanzó " + pct(avance) + " % con la alerta en " + NIVELES[e.getNivelAlerta()] + ")."));
            }
        }
    }

    // ---------- 3) Cuarentenas internas ----------

    private void ponerCuarentenas(EstadoJuego e, List<EventoPartida> eventos) {
        if (e.getNivelAlerta() < ALERTA_CUARENTENA) return;
        for (EstadoCiudad ec : e.getCiudades()) {
            if (Boolean.TRUE.equals(ec.getCerrada())) continue;
            double afectado = EstadoJuego.porcentajeAfectado(ec);
            if (afectado < umbralCiudad(ec.getCiudad()) * MULT_CUARENTENA) continue;

            ec.setCerrada(true);
            eventos.add(evento(e.getPartida(), "cuarentena", ec.getCiudad().getNombre()
                    + " entra en cuarentena: " + pct(afectado) + " % de su población afectada"
                    + " (el contagio dentro de la ciudad baja a la mitad)."));
        }
    }

    /**
     * % afectado a partir del cual una ciudad empieza a tomar medidas.
     * París y las ciudades con mejor sistema de salud reaccionan antes; las pequeñas tardan más.
     */
    static double umbralCiudad(Ciudad c) {
        if (c.getPoblacion() >= 1_000_000 || (c.getSalud() != null && c.getSalud() >= 5)) return 1.0;
        if (c.getPoblacion() < 200_000) return 3.5;
        return 2.0;
    }

    // ---------- 4) Rutas graduales ----------

    /** Lo que decidió hoy cada ciudad sobre sus rutas, para escribir UNA noticia por ciudad. */
    private static class DecisionCiudad {
        final Set<String> restringe = new TreeSet<>();
        final Set<String> casiCierra = new TreeSet<>();
        final Set<String> relaja = new TreeSet<>();
        final Set<String> reabreEconomia = new TreeSet<>();
        double afectado;
    }

    private void restringirRutas(EstadoJuego e, List<EventoPartida> eventos) {
        if (e.getNivelAlerta() < 1) return;
        int nivel = e.getNivelAlerta();
        Map<String, DecisionCiudad> decisiones = new LinkedHashMap<>();
        int fallidas = 0;

        for (Ruta ruta : e.getRutas()) {
            EstadoCiudad a = e.buscarCiudad(ruta.getOrigenId());
            EstadoCiudad b = e.buscarCiudad(ruta.getDestinoId());
            if (a == null || b == null) continue;
            // Decide la ciudad más golpeada de las dos
            EstadoCiudad responsable = EstadoJuego.porcentajeAfectado(a) >= EstadoJuego.porcentajeAfectado(b) ? a : b;
            double presion = EstadoJuego.porcentajeAfectado(responsable);
            double umbral = umbralCiudad(responsable.getCiudad());

            Ruta.Estado objetivo;
            if (nivel < ruta.nivelAlertaMinimo()) {
                objetivo = Ruta.Estado.ABIERTA;
            } else if (presion >= 3 * umbral
                    && (!ruta.getTipo().equals("AUTOROUTE") || (nivel == 3 && presion >= 6 * umbral))) {
                objetivo = Ruta.Estado.CASI_CERRADA;   // las autopistas casi nunca se cierran
            } else if (presion >= umbral) {
                objetivo = Ruta.Estado.RESTRINGIDA;
            } else {
                objetivo = Ruta.Estado.ABIERTA;
            }

            Ruta.Estado actual = ruta.getEstado();
            DecisionCiudad d = decisiones.computeIfAbsent(responsable.getCiudad().getNombre(), k -> new DecisionCiudad());
            d.afectado = presion;

            if (objetivo.ordinal() > actual.ordinal()) {
                if (random.nextDouble() < PROB_FALLA_MEDIDA) {
                    fallidas++;
                    continue;
                }
                Ruta.Estado nuevo = actual.masRestringido();   // un paso por día
                ruta.setEstado(nuevo);
                (nuevo == Ruta.Estado.CASI_CERRADA ? d.casiCierra : d.restringe).add(ruta.nombreTipo());
            } else if (objetivo.ordinal() < actual.ordinal()) {
                ruta.setEstado(actual.masAbierto());
                d.relaja.add(ruta.nombreTipo());
            } else if (actual != Ruta.Estado.ABIERTA && random.nextDouble() < PROB_REAPERTURA) {
                ruta.setEstado(actual.masAbierto());
                d.reabreEconomia.add(ruta.nombreTipo());
            }
        }

        Partida p = e.getPartida();
        for (Map.Entry<String, DecisionCiudad> entrada : decisiones.entrySet()) {
            String ciudad = entrada.getKey();
            DecisionCiudad d = entrada.getValue();
            String porque = pct(d.afectado) + " % de su población afectada";

            if (!d.restringe.isEmpty() || !d.casiCierra.isEmpty()) {
                List<String> partes = new ArrayList<>();
                if (!d.restringe.isEmpty()) partes.add("restringe " + lista(d.restringe) + " (flujo 30 %)");
                if (!d.casiCierra.isEmpty()) partes.add("casi cierra " + lista(d.casiCierra) + " (flujo 10 %)");
                eventos.add(evento(p, "cierre_ruta", ciudad + " " + String.join(" y ", partes) + ": " + porque + "."));
            }
            if (!d.relaja.isEmpty()) {
                eventos.add(evento(p, "reapertura_ruta", ciudad + " relaja las restricciones de "
                        + lista(d.relaja) + ": la presión bajó a " + porque + "."));
            }
            if (!d.reabreEconomia.isEmpty()) {
                eventos.add(evento(p, "reapertura_ruta", "Por presión económica, " + ciudad
                        + " reabre parcialmente " + lista(d.reabreEconomia) + " aunque tiene " + porque + "."));
            }
        }
        if (fallidas > 0) {
            eventos.add(evento(p, "medida_falla", fallidas == 1
                    ? "Una restricción de ruta no se cumplió hoy: los controles fallaron."
                    : fallidas + " restricciones de rutas no se cumplieron hoy: los controles fallaron."));
        }
    }

    // =====================================================================
    //  Auxiliares
    // =====================================================================

    static EventoPartida evento(Partida partida, String tipo, String descripcion) {
        return new EventoPartida(null, partida, partida.getDia(), tipo, descripcion, LocalDateTime.now());
    }

    static String num(long n) {
        return String.format(ES, "%,d", n);
    }

    static String pct(double v) {
        return String.format(ES, "%.1f", v);
    }

    private static String lista(Set<String> cosas) {
        List<String> l = new ArrayList<>(cosas);
        if (l.size() == 1) return l.get(0);
        return String.join(", ", l.subList(0, l.size() - 1)) + " y " + l.get(l.size() - 1);
    }
}
