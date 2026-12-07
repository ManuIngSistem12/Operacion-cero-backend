package operacion_cero.demo.logica;

import operacion_cero.demo.modelos.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Simula partidas completas en memoria (sin BDs) para comprobar las reglas y el balance.
 * Corre con:  mvnw test -Dtest=GameLoopTest
 */
class GameLoopTest {

    static final List<String> AGENTES = List.of("virus", "bacteria", "hongo", "parasito");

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
            {"Saint-Etienne", 175_000, "continental", 70, 516, 2_200, 3, 3},
            {"Grenoble", 160_000, "continental", 70, 212, 8_700, 4, 4},
            {"Dijon", 160_000, "continental", 75, 245, 3_900, 4, 4},
            {"Angers", 155_000, "oceanico", 78, 20, 3_600, 4, 3},
            {"Nimes", 150_000, "mediterraneo", 60, 39, 870, 2, 3},
            {"Clermont-Ferrand", 147_000, "continental", 72, 358, 3_400, 4, 4},
            {"Brest", 140_000, "oceanico", 85, 52, 2_800, 3, 3},
    };

    // origen, destino (índices desde 1), tipo de ruta
    private static final Object[][] RUTAS = {
            {1, 2, "VUELO"}, {1, 2, "TGV"}, {1, 3, "TGV"}, {1, 3, "AUTOROUTE"}, {1, 4, "VUELO"}, {1, 5, "VUELO"},
            {1, 6, "TGV"}, {1, 8, "TGV"}, {1, 9, "TGV"}, {1, 10, "TGV"}, {1, 10, "AUTOROUTE"}, {1, 12, "AUTOROUTE"},
            {1, 11, "TGV"}, {1, 16, "TGV"}, {1, 20, "VUELO"}, {2, 5, "AUTOROUTE"}, {2, 7, "AUTOROUTE"},
            {2, 13, "AUTOROUTE"}, {2, 13, "MARITIMO"}, {2, 3, "TGV"}, {2, 5, "MARITIMO"}, {3, 15, "AUTOROUTE"},
            {3, 14, "AUTOROUTE"}, {3, 16, "TGV"}, {3, 19, "AUTOROUTE"}, {4, 9, "TGV"}, {4, 7, "AUTOROUTE"},
            {6, 11, "AUTOROUTE"}, {6, 17, "AUTOROUTE"}, {6, 9, "MARITIMO"}, {11, 20, "AUTOROUTE"},
            {8, 12, "AUTOROUTE"}, {7, 18, "AUTOROUTE"}, {16, 8, "AUTOROUTE"}, {14, 19, "AUTOROUTE"},
            {15, 14, "AUTOROUTE"}, {20, 6, "MARITIMO"}, {4, 19, "AUTOROUTE"},
    };

    // =====================================================================
    //  Armado de partidas
    // =====================================================================

    private EstadoJuego nuevaPartida(String tipo) {
        Partida p = new Partida(1L, "test", "activa", 0, 0, null, LocalDateTime.now(), null, 0.0, 0);
        List<EstadoCiudad> estados = new ArrayList<>();
        for (int i = 0; i < CIUDADES.length; i++) {
            Object[] d = CIUDADES[i];
            Ciudad c = new Ciudad(i + 1, (String) d[0], 0.0, 0.0, (Integer) d[1], (String) d[2],
                    (Integer) d[3], (Integer) d[4], (Integer) d[5], (Integer) d[6], 4, (Integer) d[7], "test");
            estados.add(new EstadoCiudad(p, c, 0, 0, 0, 0, false, LocalDateTime.now()));
        }
        List<Ruta> rutas = new ArrayList<>();
        for (Object[] r : RUTAS) rutas.add(new Ruta((Integer) r[0], (Integer) r[1], (String) r[2]));

        EstadoJuego e = new EstadoJuego(p, GameLoop.crearAgente(tipo), estados, rutas);
        e.getCatalogoMutaciones().addAll(catalogo(tipo));
        return e;
    }

    /**
     * 15 mutaciones por agente (5 por clase, en cadena de requisitos), con los mismos ids que la BD:
     * virus 1-15, bacteria 16-30, hongo 31-45, parásito 46-60. Las especiales llevan el texto de la BD.
     */
    static List<Mutacion> catalogo(String tipo) {
        Map<Integer, String[]> especiales = Map.of(
                4, new String[]{"Portadores asintomáticos", "Retrasa la detección 2 días"},
                16, new String[]{"Vía agua contaminada", "+20 % infectividad por el agua"},
                21, new String[]{"Resistencia a desinfectantes", "Anula la cloración y los desinfectantes"},
                23, new String[]{"Resistencia a antibióticos 2 (MDR)", "Cura 50 % más lenta"},
                39, new String[]{"Esporas durmientes", "Puede rebrotar en ciudades limpias"},
                48, new String[]{"Vía agua (helmintos)", "+15 % por agua sin tratar"},
                50, new String[]{"Resistencia a altitud", "Infecta ciudades de montaña"},
                54, new String[]{"Resistencia al control de vector", "Ignora la fumigación"},
                55, new String[]{"Quistes durmientes", "Rebrota en ciudades curadas"});

        int base = 1 + AGENTES.indexOf(tipo) * 15;
        List<Mutacion> lista = new ArrayList<>();
        int id = base;
        for (String clase : List.of("infeccion", "resistencia", "letalidad")) {
            Mutacion previa = null;
            for (int nivel = 1; nivel <= 5; nivel++) {
                String[] esp = especiales.get(id);
                String nombre = esp != null ? esp[0] : clase + " " + nivel;
                String efecto = esp != null ? esp[1] : "+" + (10 + nivel * 2) + " % de " + clase;
                Mutacion m = new Mutacion(id++, null, nombre, clase, 5 * nivel, efecto, previa);
                lista.add(m);
                previa = m;
            }
        }
        return lista;
    }

    // =====================================================================
    //  Jugadores automáticos
    // =====================================================================

    /** Orden de compra: qué clase prefiere el jugador (las demás después). */
    enum Estrategia {
        NADA(List.of()),
        BUENA(List.of("infeccion", "resistencia", "letalidad")),
        RESISTENCIA_PRIMERO(List.of("resistencia", "infeccion", "letalidad")),
        LETALIDAD_PRIMERO(List.of("letalidad", "infeccion", "resistencia"));

        final List<String> prioridad;
        Estrategia(List<String> prioridad) { this.prioridad = prioridad; }
    }

    record Partida_(String resultado, int dia, double pctMuertos, double cura, int mutaciones,
                    List<EventoPartida> eventos, List<List<Ruta>> rutasPorDia) { }

    private Partida_ jugar(String tipo, long semilla, Estrategia estrategia, int ciudadInicial) {
        GameLoop loop = new GameLoop(new Random(semilla));
        EstadoJuego e = nuevaPartida(tipo);
        loop.iniciar(e, ciudadInicial);

        List<EventoPartida> todos = new ArrayList<>();
        List<List<Ruta>> rutasPorDia = new ArrayList<>();
        GameLoop.ResultadoDia r;
        do {
            r = loop.avanzarDia(e);
            todos.addAll(r.eventos());
            List<Ruta> foto = new ArrayList<>();
            for (Ruta ruta : e.getRutas()) {
                foto.add(new Ruta(ruta.getOrigenId(), ruta.getDestinoId(), ruta.getTipo(), ruta.getEstado()));
            }
            rutasPorDia.add(foto);
            comprar(loop, e, estrategia);
        } while (GameLoop.EN_CURSO.equals(r.resultado()));

        assertEquals("finalizada", e.getPartida().getEstado());
        return new Partida_(r.resultado(), r.dia(), e.totalMuertos() * 100.0 / e.poblacionTotal(),
                e.getProgresoCura(), e.getMutaciones().size(), todos, rutasPorDia);
    }

    private void comprar(GameLoop loop, EstadoJuego e, Estrategia estrategia) {
        for (String clase : estrategia.prioridad) {
            boolean compro = true;
            while (compro) {
                compro = false;
                for (Mutacion m : e.getCatalogoMutaciones()) {
                    if (clase.equals(m.getClase()) && loop.motivoNoComprable(e, m) == null) {
                        loop.comprarMutacion(e, m);
                        compro = true;
                        break;
                    }
                }
            }
            // No pasa a la siguiente clase hasta terminar esta (ahorra para la siguiente del árbol)
            for (Mutacion m : e.getCatalogoMutaciones()) {
                if (clase.equals(m.getClase()) && !e.tieneMutacion(m.getId())) return;
            }
        }
    }

    // =====================================================================
    //  Tests de balance
    // =====================================================================

    @Test
    void comprandoBienSePuedeGanar() {
        for (String tipo : AGENTES) {
            int victorias = 0;
            for (long semilla = 1; semilla <= 10; semilla++) {
                Partida_ p = jugar(tipo, semilla, Estrategia.BUENA, semilla % 2 == 0 ? 1 : 3);
                if (GameLoop.VICTORIA.equals(p.resultado())) victorias++;
            }
            System.out.printf("%-9s estrategia BUENA: %d/10 victorias%n", tipo, victorias);
            assertTrue(victorias >= 4, tipo + " debería ganar al menos 4 de 10 partidas jugando bien, ganó " + victorias);
        }
    }

    @Test
    void sinComprarNadaSePierde() {
        for (String tipo : AGENTES) {
            for (long semilla = 1; semilla <= 5; semilla++) {
                Partida_ p = jugar(tipo, semilla, Estrategia.NADA, 1);
                assertEquals(GameLoop.DERROTA, p.resultado(), tipo + " sin mutaciones no debería ganar");
            }
        }
    }

    @Test
    void reporteDeBalance() {
        System.out.println("agente    estrategia         victorias  dia medio  muertos medio  cura media");
        for (String tipo : AGENTES) {
            for (Estrategia est : Estrategia.values()) {
                int v = 0, dias = 0;
                double muertos = 0, cura = 0;
                int n = 10;
                for (long s = 1; s <= n; s++) {
                    Partida_ p = jugar(tipo, 100 + s, est, s % 2 == 0 ? 1 : 3);
                    if (GameLoop.VICTORIA.equals(p.resultado())) v++;
                    dias += p.dia();
                    muertos += p.pctMuertos();
                    cura += p.cura();
                }
                System.out.printf("%-9s %-18s %3d/%d     %6.0f     %8.1f %%     %6.1f %%%n",
                        tipo, est, v, n, dias / (double) n, muertos / n, cura / n);
            }
        }
    }

    @Test
    void ningunaPartidaEsIgual() {
        Partida_ a = jugar("virus", 1, Estrategia.BUENA, 1);
        Partida_ b = jugar("virus", 2, Estrategia.BUENA, 1);
        List<String> textosA = a.eventos().stream().map(EventoPartida::getDescripcion).toList();
        List<String> textosB = b.eventos().stream().map(EventoPartida::getDescripcion).toList();
        assertNotEquals(textosA, textosB);
    }

    // =====================================================================
    //  Tests de reglas
    // =====================================================================

    @Test
    void lasRutasSeRestringenPasoAPasoYEnOrden() {
        Partida_ p = jugar("virus", 3, Estrategia.BUENA, 1);
        List<List<Ruta>> dias = p.rutasPorDia();
        int primerDiaVuelo = -1, primerDiaAutopista = -1;
        boolean huboRestriccion = false;

        for (int d = 0; d < dias.size(); d++) {
            for (int i = 0; i < dias.get(d).size(); i++) {
                Ruta hoy = dias.get(d).get(i);
                Ruta ayer = d == 0 ? new Ruta(hoy.getOrigenId(), hoy.getDestinoId(), hoy.getTipo()) : dias.get(d - 1).get(i);
                // Nunca salta dos niveles en un día
                assertTrue(Math.abs(hoy.getEstado().ordinal() - ayer.getEstado().ordinal()) <= 1,
                        "La ruta " + hoy + " cambió dos niveles en un día");
                if (hoy.getEstado() != Ruta.Estado.ABIERTA) {
                    huboRestriccion = true;
                    if ((hoy.getTipo().equals("VUELO") || hoy.getTipo().equals("MARITIMO")) && primerDiaVuelo < 0) primerDiaVuelo = d;
                    if (hoy.getTipo().equals("AUTOROUTE") && primerDiaAutopista < 0) primerDiaAutopista = d;
                }
            }
        }
        assertTrue(huboRestriccion, "El país debería restringir alguna ruta");
        assertTrue(primerDiaVuelo >= 0, "Deberían restringirse vuelos o puertos");
        if (primerDiaAutopista >= 0) {
            assertTrue(primerDiaVuelo <= primerDiaAutopista, "Las autopistas no se restringen antes que vuelos/puertos");
        }
    }

    @Test
    void lasNoticiasExplicanElPorque() {
        Partida_ p = jugar("bacteria", 4, Estrategia.BUENA, 3);
        List<String> textos = p.eventos().stream().map(EventoPartida::getDescripcion).toList();
        assertTrue(textos.stream().anyMatch(t -> t.contains("infectados en") && t.contains("ciudades")),
                "La subida de alerta debe decir cuántos infectados y en cuántas ciudades");
        assertTrue(textos.stream().anyMatch(t -> t.contains("% de su población afectada")),
                "Las restricciones deben decir el % afectado");
        assertTrue(textos.stream().anyMatch(t -> t.contains("cloración")),
                "La medida contra una bacteria es la cloración");
        textos.stream().limit(15).forEach(t -> System.out.println("  noticia: " + t));
    }

    @Test
    void cadaMutacionEspecialTieneSuEfecto() {
        Map<Integer, Mutacion> porId = new HashMap<>();
        for (String tipo : AGENTES) for (Mutacion m : catalogo(tipo)) porId.put(m.getId(), m);

        EfectosMutaciones asintomaticos = EfectosMutaciones.de(List.of(porId.get(4)));
        assertTrue(asintomaticos.getDeteccion() > 1.5, "Portadores asintomáticos retrasa la detección");

        EfectosMutaciones mdr = EfectosMutaciones.de(List.of(porId.get(23)));
        assertEquals(0.5, mdr.getCura(), 1e-9, "MDR: la cura avanza un 50 % más lento");

        assertTrue(EfectosMutaciones.de(List.of(porId.get(50))).isIgnoraAltitud());
        assertTrue(EfectosMutaciones.de(List.of(porId.get(39))).isLatente());
        assertTrue(EfectosMutaciones.de(List.of(porId.get(55))).isLatente());
        assertTrue(EfectosMutaciones.de(List.of(porId.get(16))).getAguaSucia() > 0);
        assertTrue(EfectosMutaciones.de(List.of(porId.get(48))).getAguaSucia() > 0);
        assertTrue(EfectosMutaciones.de(List.of(porId.get(21))).isContraMedida());
        assertTrue(EfectosMutaciones.de(List.of(porId.get(54))).isContraMedida());

        // El porcentaje del texto se usa: +20 % de infección multiplica el contagio por 1,2
        assertEquals(1.2, EfectosMutaciones.de(List.of(porId.get(16))).getContagio(), 1e-9);

        for (int id : List.of(4, 16, 21, 23, 39, 48, 50, 54, 55)) {
            System.out.println("  " + id + " " + porId.get(id).getNombre() + " -> "
                    + EfectosMutaciones.describir(porId.get(id)));
        }
    }

    @Test
    void lasMutacionesEspontaneasSonGratisYRespetanRequisitos() {
        int espontaneas = 0;
        for (long semilla = 1; semilla <= 5; semilla++) {
            GameLoop loop = new GameLoop(new Random(semilla));
            EstadoJuego e = nuevaPartida("virus");
            loop.iniciar(e, 1);
            GameLoop.ResultadoDia r;
            do {
                int puntosAntes = e.getPartida().getPuntos();
                r = loop.avanzarDia(e);
                for (Mutacion m : r.mutacionesEspontaneas()) {
                    espontaneas++;
                    assertTrue(m.getRequiere() == null || e.tieneMutacion(m.getRequiere().getId()));
                    assertEquals(puntosAntes + r.puntosGanados(), e.getPartida().getPuntos(), "No debe cobrar puntos");
                }
            } while (GameLoop.EN_CURSO.equals(r.resultado()));
        }
        assertTrue(espontaneas > 0, "Un virus debería mutar solo alguna vez en 5 partidas");
    }

    @Test
    void comprarMutacionValidaPuntosYPrerrequisitos() {
        GameLoop loop = new GameLoop(new Random(1));
        EstadoJuego e = nuevaPartida("virus");
        loop.iniciar(e, 1);
        List<Mutacion> tienda = e.getCatalogoMutaciones();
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
