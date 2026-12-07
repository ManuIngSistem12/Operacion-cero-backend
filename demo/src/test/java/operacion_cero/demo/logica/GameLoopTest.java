package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Simula partidas completas en memoria (sin BDs) para revisar que la lógica
 * termina y que el balance tiene sentido. Corre con:  mvnw test -Dtest=GameLoopTest
 */
class GameLoopTest {

    // nombre, población, clima, humedad, altitud, densidad, higiene, salud
    private static final Object[][] CIUDADES = {
            {"Paris", 2_100_000, "oceanico", 70, 35, 20_000, 4, 5},
            {"Marseille", 870_000, "mediterraneo", 60, 12, 3_600, 3, 4},
            {"Lyon", 520_000, "continental", 72, 170, 11_000, 4, 5},
            {"Toulouse", 500_000, "oceanico", 70, 150, 4_200, 4, 4},
            {"Nice", 340_000, "mediterraneo", 65, 10, 4_800, 3, 4},
            {"Nantes", 320_000, "oceanico", 80, 20, 4_900, 4, 4},
            {"Montpellier", 300_000, "mediterraneo", 65, 27, 5_200, 3, 4},
            {"Strasbourg", 290_000, "continental", 75, 140, 3_700, 4, 5},
            {"Bordeaux", 260_000, "oceanico", 78, 6, 5_300, 4, 4},
            {"Lille", 235_000, "oceanico", 80, 20, 6_700, 3, 4},
            {"Rennes", 220_000, "oceanico", 80, 30, 4_400, 4, 4},
            {"Reims", 180_000, "continental", 78, 83, 1_900, 3, 3},
            {"Toulon", 180_000, "mediterraneo", 62, 1, 4_200, 3, 3},
            {"Le Havre", 165_000, "oceanico", 82, 10, 3_500, 3, 3},
            {"Grenoble", 160_000, "continental", 70, 212, 8_700, 4, 4},
            {"Dijon", 160_000, "continental", 75, 245, 3_900, 4, 4},
            {"Angers", 155_000, "oceanico", 78, 20, 3_600, 4, 3},
            {"Nimes", 150_000, "mediterraneo", 60, 39, 870, 3, 3},
            {"Clermont-Ferrand", 147_000, "continental", 72, 358, 3_400, 4, 4},
            {"Brest", 140_000, "oceanico", 85, 52, 2_800, 3, 3},
    };

    // Rutas (índices de CIUDADES, empezando en 1): un grafo conexo parecido al de Neo4j
    private static final int[][] RUTAS = {
            {1, 2}, {1, 3}, {1, 4}, {1, 8}, {1, 9}, {1, 10}, {1, 6}, {1, 12},
            {2, 5}, {2, 7}, {2, 13}, {2, 3}, {3, 15}, {3, 16}, {3, 19}, {4, 9}, {4, 7},
            {6, 11}, {6, 17}, {11, 20}, {10, 14}, {8, 12}, {7, 18}, {16, 8}, {14, 1},
    };

    private EstadoJuego nuevaPartida(AgenteJuego agente) {
        Partida p = new Partida(1L, "test", "activa", 0, 0, null, LocalDateTime.now(), null, 0.0, 0);
        List<EstadoCiudad> estados = new ArrayList<>();
        for (int i = 0; i < CIUDADES.length; i++) {
            Object[] d = CIUDADES[i];
            Ciudad c = new Ciudad(i + 1, (String) d[0], 0.0, 0.0, (Integer) d[1], (String) d[2],
                    (Integer) d[3], (Integer) d[4], (Integer) d[5], (Integer) d[6], 4, (Integer) d[7], "test");
            estados.add(new EstadoCiudad(p, c, 0, 0, 0, 0, false, LocalDateTime.now()));
        }
        Map<Integer, Set<Integer>> rutas = new HashMap<>();
        for (int[] r : RUTAS) {
            rutas.computeIfAbsent(r[0], k -> new HashSet<>()).add(r[1]);
            rutas.computeIfAbsent(r[1], k -> new HashSet<>()).add(r[0]);
        }
        return new EstadoJuego(p, agente, estados, rutas);
    }

    /** 15 mutaciones por clase, con cadena de prerrequisitos y costo creciente. */
    private List<Mutacion> catalogo() {
        List<Mutacion> lista = new ArrayList<>();
        int id = 1;
        for (String clase : List.of("infeccion", "letalidad", "resistencia")) {
            Mutacion previa = null;
            for (int nivel = 1; nivel <= 15; nivel++) {
                Mutacion m = new Mutacion(id++, null, clase + " " + nivel, clase, 3 + nivel * 2, "", previa);
                lista.add(m);
                previa = m;
            }
        }
        return lista;
    }

    /** Jugador simple: compra la mutación más barata disponible, priorizando letalidad. */
    private String jugar(String tipo, long semilla, boolean compra) {
        GameLoop loop = new GameLoop(new Random(semilla));
        EstadoJuego e = nuevaPartida(GameLoop.crearAgente(tipo));
        loop.iniciar(e, 1);
        List<Mutacion> tienda = catalogo();
        tienda.sort(Comparator.comparing((Mutacion m) -> !m.getClase().equals("letalidad"))
                .thenComparing(Mutacion::getCosto));

        GameLoop.ResultadoDia r;
        do {
            r = loop.avanzarDia(e);
            if (compra) {
                for (Mutacion m : tienda) {
                    if (loop.motivoNoComprable(e, m) == null) loop.comprarMutacion(e, m);
                }
            }
        } while (GameLoop.EN_CURSO.equals(r.resultado()));

        System.out.printf("%-9s compra=%-5s -> %-8s dia %3d | muertos %5.1f%% | cura %5.1f%% | mutaciones %2d | eventos ultimo dia: %s%n",
                tipo, compra, r.resultado(), r.dia(),
                e.totalMuertos() * 100.0 / e.poblacionTotal(), e.getProgresoCura(),
                e.getMutaciones().size(), r.eventos().stream().map(EventoPartida::getDescripcion).toList());
        assertEquals("finalizada", e.getPartida().getEstado());
        return r.resultado();
    }

    @Test
    void unaPartidaSiempreTermina() {
        for (String tipo : List.of("virus", "bacteria", "hongo", "parasito")) {
            for (long semilla = 1; semilla <= 3; semilla++) {
                jugar(tipo, semilla, true);
            }
            jugar(tipo, 1, false);
        }
    }

    @Test
    void sinComprarNadaSePierde() {
        assertEquals(GameLoop.DERROTA, jugar("virus", 7, false));
    }

    @Test
    void comprarMutacionValidaPuntosYPrerrequisitos() {
        GameLoop loop = new GameLoop(new Random(1));
        EstadoJuego e = nuevaPartida(new Virus());
        loop.iniciar(e, 1);
        List<Mutacion> tienda = catalogo();
        Mutacion primera = tienda.get(0);   // costo 5, sin requisito
        Mutacion segunda = tienda.get(1);   // requiere la primera

        assertEquals("Primero necesitas la mutación previa", loop.motivoNoComprable(e, segunda));
        assertNull(loop.motivoNoComprable(e, primera));
        loop.comprarMutacion(e, primera);
        assertEquals(0, e.getPartida().getPuntos());
        assertEquals("Ya tienes esta mutación", loop.motivoNoComprable(e, primera));
        assertEquals("Puntos insuficientes", loop.motivoNoComprable(e, segunda));
    }
}
