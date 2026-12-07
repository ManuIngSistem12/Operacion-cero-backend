package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.EventoPartida;
import operacion_cero.demo.modelos.Mutacion;
import operacion_cero.demo.modelos.Partida;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Une todo. Cada llamada a avanzarDia() es un turno:
 *   medidas y azar del día -> propagar -> el país reacciona -> mutación espontánea -> puntos -> ¿fin?
 *
 * Uso desde JuegoService:
 * <pre>
 *   EstadoJuego e = ... cargar de Postgres/Neo4j ...
 *   GameLoop.ResultadoDia r = gameLoop.avanzarDia(e);
 *   ... guardar ciudades, partida, eventos, r.rutasCambiadas(), r.mutacionesEspontaneas(), r.contagios() ...
 * </pre>
 */
@Component
public class GameLoop {

    // --- Condiciones de fin (ajustar aquí) ---
    static final double PORCENTAJE_VICTORIA = 80.0;  // también se gana si muere el 80 % de Francia
    static final int    MAX_DIAS            = 365;
    // Probabilidad diaria de mutación espontánea = velocidadMutacion / 100 x este valor
    // (virus 90 -> 4,5 % al día; hongo 30 -> 1,5 % al día)
    static final double PROB_MUTACION_ESPONTANEA = 0.05;

    public static final String EN_CURSO = "en_curso";
    public static final String VICTORIA = "victoria";
    public static final String DERROTA  = "derrota";

    private final Random random;
    private final MotorPropagacion motor;
    private final RespuestaDelPais respuesta;
    private final SistemaPuntos puntos;

    /** Spring usa este constructor. */
    public GameLoop() {
        this(new Random());
    }

    /** Para pruebas: con la misma semilla, la partida sale siempre igual. */
    public GameLoop(Random random) {
        this.random = random;
        this.motor = new MotorPropagacion(random);
        this.respuesta = new RespuestaDelPais(random);
        this.puntos = new SistemaPuntos();
    }

    /** Lo que el frontend necesita mostrar y JuegoService necesita guardar después de cada turno. */
    public record ResultadoDia(int dia,
                               long nuevosInfectados,
                               long nuevasMuertes,
                               long nuevosRecuperados,
                               int puntosGanados,
                               int puntosTotales,
                               double progresoCura,
                               int nivelAlerta,
                               List<String> ciudadesNuevas,
                               List<EventoPartida> eventos,
                               String resultado,
                               List<Ruta> rutasCambiadas,
                               List<Mutacion> mutacionesEspontaneas,
                               List<String> ciudadesArrasadas,
                               List<MotorPropagacion.Contagio> contagios) { }

    /** Convierte agente.tipo de la BD en la clase con su biología. */
    public static AgenteJuego crearAgente(String tipo) {
        return switch (tipo.toLowerCase()) {
            case "virus"    -> new Virus();
            case "bacteria" -> new Bacteria();
            case "hongo"    -> new Hongo();
            case "parasito" -> new Parasito();
            default -> throw new IllegalArgumentException("Agente desconocido: " + tipo);
        };
    }

    /** Día 0: el jugador elige dónde empieza la enfermedad. */
    public void iniciar(EstadoJuego e, int ciudadInicialId) {
        Partida p = e.getPartida();
        p.setDia(0);
        p.setEstado("activa");
        puntos.iniciar(p);
        motor.infectarCiudadInicial(e, ciudadInicialId);
    }

    public ResultadoDia avanzarDia(EstadoJuego e) {
        Partida p = e.getPartida();
        if (!"activa".equals(p.getEstado())) {
            throw new IllegalStateException("La partida no está activa (estado: " + p.getEstado() + ")");
        }
        p.setDia(p.getDia() + 1);

        EfectosMutaciones efectos = EfectosMutaciones.de(e.getMutaciones());
        RespuestaDelPais.ModificadoresDia mod = respuesta.prepararDia(e, efectos);
        MotorPropagacion.Propagacion hoy = motor.propagarDia(e, efectos, mod);

        List<EventoPartida> eventos = new ArrayList<>(mod.eventos());
        eventos.addAll(hoy.eventos());
        eventos.addAll(respuesta.reaccionar(e, efectos));

        List<Mutacion> espontaneas = mutacionEspontanea(e, eventos);
        int ganados = puntos.otorgar(e, hoy);
        for (String ciudad : hoy.ciudadesArrasadas()) {
            eventos.add(RespuestaDelPais.evento(p, "ciudad_arrasada", ciudad
                    + " queda arrasada: no le queda nadie sano (+" + SistemaPuntos.PUNTOS_POR_CIUDAD_ARRASADA + " puntos)."));
        }

        String resultado = revisarFin(e);
        if (!EN_CURSO.equals(resultado)) {
            p.setEstado("finalizada");
            p.setFinalizadaEn(LocalDateTime.now());
            eventos.add(RespuestaDelPais.evento(p, resultado,
                    VICTORIA.equals(resultado) ? motivoVictoria(e) : motivoDerrota(e)));
        }

        return new ResultadoDia(p.getDia(), hoy.nuevosInfectados(), hoy.nuevasMuertes(),
                hoy.nuevosRecuperados(), ganados, p.getPuntos(), e.getProgresoCura(),
                e.getNivelAlerta(), hoy.ciudadesNuevas(), eventos, resultado,
                e.rutasCambiadas(), espontaneas, hoy.ciudadesArrasadas(), hoy.contagios());
    }

    /**
     * Con una probabilidad que depende de la velocidad de mutación del agente, la enfermedad
     * gana GRATIS una de las mutaciones que ya podría comprar.
     */
    private List<Mutacion> mutacionEspontanea(EstadoJuego e, List<EventoPartida> eventos) {
        double prob = e.getAgente().getVelocidadMutacion() / 100.0 * PROB_MUTACION_ESPONTANEA;
        if (random.nextDouble() >= prob) return List.of();

        List<Mutacion> disponibles = e.mutacionesDisponibles();
        if (disponibles.isEmpty()) return List.of();

        Mutacion m = disponibles.get(random.nextInt(disponibles.size()));
        e.getMutaciones().add(m);
        eventos.add(RespuestaDelPais.evento(e.getPartida(), "mutacion_espontanea",
                "¡La enfermedad mutó sola: " + m.getNombre() + "! (un " + e.getAgente().getTipo()
                        + " muta con velocidad " + e.getAgente().getVelocidadMutacion() + "/100)"));
        return List.of(m);
    }

    /** Delegados para que el servicio sólo necesite el GameLoop. */
    public String motivoNoComprable(EstadoJuego e, Mutacion m) {
        return puntos.motivoNoComprable(e, m);
    }

    public void comprarMutacion(EstadoJuego e, Mutacion m) {
        puntos.comprar(e, m);
    }

    /**
     * Victoria (PDF): no queda nadie sano en Francia (los recuperados no cuentan como sanos),
     * o muere el 80 % de la población.
     * Derrota: la cura llega al 100 %, la enfermedad se extingue o pasan 365 días.
     */
    String revisarFin(EstadoJuego e) {
        double pctMuertos = e.totalMuertos() * 100.0 / e.poblacionTotal();
        if (e.totalSanos() == 0 || pctMuertos >= PORCENTAJE_VICTORIA) return VICTORIA;
        if (e.getProgresoCura() >= 100) return DERROTA;
        if (e.totalInfectados() == 0) return DERROTA;
        if (e.getPartida().getDia() >= MAX_DIAS) return DERROTA;
        return EN_CURSO;
    }

    private String motivoVictoria(EstadoJuego e) {
        String porque = e.totalSanos() == 0
                ? "no queda nadie sano en el país"
                : "murió el " + RespuestaDelPais.pct(e.totalMuertos() * 100.0 / e.poblacionTotal()) + " % de la población";
        return "Francia ha caído: " + porque + ". ¡Victoria en el día " + e.getPartida().getDia() + "!";
    }

    private String motivoDerrota(EstadoJuego e) {
        if (e.getProgresoCura() >= 100) return "Francia completó la cura. Derrota.";
        if (e.totalInfectados() == 0) return "La enfermedad se extinguió. Derrota.";
        return "Se acabó el tiempo. Derrota.";
    }
}
