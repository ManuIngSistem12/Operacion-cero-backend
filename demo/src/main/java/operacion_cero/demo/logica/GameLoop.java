package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.EventoPartida;
import operacion_cero.demo.modelos.Mutacion;
import operacion_cero.demo.modelos.Partida;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * Une todo. Cada llamada a avanzarDia() es un turno:
 *   propagar -> el país reacciona -> puntos -> ¿victoria o derrota?
 *
 * Uso desde el servicio de Cris:
 * <pre>
 *   EstadoJuego e = ... cargar de Postgres/Neo4j/Redis ...
 *   GameLoop.ResultadoDia r = gameLoop.avanzarDia(e);
 *   ... guardar e.getCiudades(), e.getPartida(), r.eventos() y el estado global en Redis ...
 * </pre>
 */
@Component
public class GameLoop {

    // --- Condiciones de fin (ajustar aquí) ---
    static final double PORCENTAJE_VICTORIA = 80.0;  // % de Francia muerta para ganar
    static final int    MAX_DIAS            = 365;

    public static final String EN_CURSO = "en_curso";
    public static final String VICTORIA = "victoria";
    public static final String DERROTA  = "derrota";

    private final MotorPropagacion motor;
    private final RespuestaDelPais respuesta;
    private final SistemaPuntos puntos;

    /** Spring usa este constructor. */
    public GameLoop() {
        this(new Random());
    }

    /** Para pruebas: con la misma semilla, la partida sale siempre igual. */
    public GameLoop(Random random) {
        this.motor = new MotorPropagacion(random);
        this.respuesta = new RespuestaDelPais();
        this.puntos = new SistemaPuntos();
    }

    /** Lo que el frontend necesita mostrar después de cada turno. */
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
                               String resultado) { }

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

        MotorPropagacion.Propagacion hoy = motor.propagarDia(e);
        List<EventoPartida> eventos = respuesta.reaccionar(e);
        int ganados = puntos.otorgar(e, hoy);

        String resultado = revisarFin(e);
        if (!EN_CURSO.equals(resultado)) {
            p.setEstado("finalizada");
            p.setFinalizadaEn(LocalDateTime.now());
            eventos.add(RespuestaDelPais.evento(p, resultado,
                    VICTORIA.equals(resultado)
                            ? "Francia ha caído. ¡Victoria en el día " + p.getDia() + "!"
                            : motivoDerrota(e)));
        }

        return new ResultadoDia(p.getDia(), hoy.nuevosInfectados(), hoy.nuevasMuertes(),
                hoy.nuevosRecuperados(), ganados, p.getPuntos(), e.getProgresoCura(),
                e.getNivelAlerta(), hoy.ciudadesNuevas(), eventos, resultado);
    }

    /** Delegados para que el controlador sólo necesite el GameLoop. */
    public String motivoNoComprable(EstadoJuego e, Mutacion m) {
        return puntos.motivoNoComprable(e, m);
    }

    public void comprarMutacion(EstadoJuego e, Mutacion m) {
        puntos.comprar(e, m);
    }

    String revisarFin(EstadoJuego e) {
        double pctMuertos = e.totalMuertos() * 100.0 / e.poblacionTotal();
        if (pctMuertos >= PORCENTAJE_VICTORIA) return VICTORIA;
        if (e.getProgresoCura() >= 100) return DERROTA;
        if (e.totalInfectados() == 0) return DERROTA;
        if (e.getPartida().getDia() >= MAX_DIAS) return DERROTA;
        return EN_CURSO;
    }

    private String motivoDerrota(EstadoJuego e) {
        if (e.getProgresoCura() >= 100) return "Francia completó la cura. Derrota.";
        if (e.totalInfectados() == 0) return "La enfermedad se extinguió. Derrota.";
        return "Se acabó el tiempo. Derrota.";
    }
}
