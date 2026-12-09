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

    // Datos REALES de la BD (ciudades y mutaciones de PostgreSQL, rutas de Neo4j), para que el balance
    // que miden los tests sea el mismo que vive el jugador.
    // id, nombre, población, clima, humedad, altitud, densidad, higiene, agua potable, salud
    private static final Object[][] CIUDADES = {
            {1, "París", 2_133_111, "oceanico", 75, 35, 20_240, 5, 5, 5},
            {2, "Marsella", 877_215, "mediterraneo", 58, 12, 3_646, 5, 5, 5},
            {3, "Lyon", 520_774, "oceanico", 70, 173, 10_870, 5, 5, 5},
            {4, "Toulouse", 511_684, "oceanico", 70, 146, 4_330, 5, 5, 5},
            {5, "Niza", 342_669, "mediterraneo", 62, 10, 4_760, 4, 5, 4},
            {6, "Nantes", 325_070, "oceanico", 80, 10, 4_985, 4, 5, 4},
            {7, "Montpellier", 307_101, "mediterraneo", 60, 40, 5_400, 4, 5, 4},
            {8, "Estrasburgo", 291_709, "oceanico", 75, 139, 3_725, 4, 5, 4},
            {9, "Burdeos", 265_328, "oceanico", 78, 10, 5_370, 4, 5, 4},
            {10, "Lille", 236_234, "oceanico", 80, 23, 6_790, 4, 5, 4},
            {11, "Rennes", 220_488, "oceanico", 80, 52, 4_370, 4, 5, 4},
            {12, "Reims", 182_460, "oceanico", 76, 83, 3_890, 3, 5, 4},
            {13, "Toulon", 170_735, "mediterraneo", 58, 10, 3_990, 3, 5, 4},
            {14, "Saint-Étienne", 169_390, "oceanico", 72, 516, 2_120, 3, 5, 3},
            {15, "Le Havre", 165_830, "oceanico", 80, 30, 3_540, 3, 5, 4},
            {16, "Grenoble", 158_198, "oceanico", 72, 214, 8_740, 3, 5, 3},
            {17, "Dijon", 158_002, "oceanico", 74, 245, 3_910, 3, 5, 4},
            {18, "Angers", 155_850, "oceanico", 78, 41, 3_650, 3, 5, 4},
            {19, "Nîmes", 149_818, "mediterraneo", 56, 39, 925, 3, 5, 4},
            {20, "Clermont-Ferrand", 147_284, "oceanico", 70, 400, 3_450, 3, 5, 3},
    };

    // Las 94 rutas: origen, destino (ids de ciudad), tipo
    private static final Object[][] RUTAS = {
            {1, 2, "AUTOROUTE"}, {1, 2, "TGV"}, {1, 2, "VUELO"}, {1, 3, "AUTOROUTE"}, {1, 3, "TGV"},
            {1, 3, "VUELO"}, {1, 4, "AUTOROUTE"}, {1, 4, "TGV"}, {1, 4, "VUELO"}, {1, 5, "VUELO"},
            {1, 6, "AUTOROUTE"}, {1, 6, "TGV"}, {1, 6, "VUELO"}, {1, 7, "VUELO"}, {1, 8, "AUTOROUTE"},
            {1, 8, "TGV"}, {1, 9, "AUTOROUTE"}, {1, 9, "TGV"}, {1, 9, "VUELO"}, {1, 10, "AUTOROUTE"},
            {1, 10, "TGV"}, {1, 11, "AUTOROUTE"}, {1, 11, "TGV"}, {1, 12, "AUTOROUTE"}, {1, 12, "TGV"},
            {1, 15, "AUTOROUTE"}, {1, 17, "AUTOROUTE"}, {1, 17, "TGV"}, {1, 18, "AUTOROUTE"}, {1, 18, "TGV"},
            {1, 20, "AUTOROUTE"}, {2, 3, "AUTOROUTE"}, {2, 3, "TGV"}, {2, 4, "VUELO"}, {2, 5, "AUTOROUTE"},
            {2, 5, "MARITIMO"}, {2, 5, "TGV"}, {2, 6, "VUELO"}, {2, 7, "AUTOROUTE"}, {2, 7, "TGV"},
            {2, 9, "MARITIMO"}, {2, 9, "VUELO"}, {2, 13, "AUTOROUTE"}, {2, 13, "MARITIMO"}, {2, 13, "TGV"},
            {2, 15, "MARITIMO"}, {2, 16, "AUTOROUTE"}, {2, 19, "AUTOROUTE"}, {2, 19, "TGV"}, {3, 4, "TGV"},
            {3, 4, "VUELO"}, {3, 5, "AUTOROUTE"}, {3, 5, "VUELO"}, {3, 6, "VUELO"}, {3, 7, "AUTOROUTE"},
            {3, 7, "TGV"}, {3, 8, "AUTOROUTE"}, {3, 8, "TGV"}, {3, 9, "VUELO"}, {3, 14, "AUTOROUTE"},
            {3, 16, "AUTOROUTE"}, {3, 16, "TGV"}, {3, 17, "AUTOROUTE"}, {3, 17, "TGV"}, {3, 20, "AUTOROUTE"},
            {4, 5, "VUELO"}, {4, 7, "AUTOROUTE"}, {4, 7, "TGV"}, {4, 9, "AUTOROUTE"}, {4, 9, "TGV"},
            {4, 20, "AUTOROUTE"}, {5, 6, "VUELO"}, {5, 7, "AUTOROUTE"}, {5, 9, "VUELO"}, {5, 13, "AUTOROUTE"},
            {5, 13, "MARITIMO"}, {6, 9, "AUTOROUTE"}, {6, 9, "MARITIMO"}, {6, 11, "AUTOROUTE"}, {6, 11, "TGV"},
            {6, 15, "MARITIMO"}, {6, 18, "AUTOROUTE"}, {6, 18, "TGV"}, {7, 13, "AUTOROUTE"}, {7, 19, "AUTOROUTE"},
            {7, 19, "TGV"}, {8, 12, "AUTOROUTE"}, {8, 12, "TGV"}, {8, 17, "AUTOROUTE"}, {9, 15, "MARITIMO"},
            {10, 12, "AUTOROUTE"}, {11, 15, "AUTOROUTE"}, {11, 18, "AUTOROUTE"}, {14, 20, "AUTOROUTE"},
    };

    // Las 60 mutaciones: id, agente, nombre, clase, costo, efecto, id de la que requiere (0 = ninguna)
    private static final Object[][] MUTACIONES = {
            {1, "virus", "Transmisión aérea 1", "infeccion", 5, "+10 infectividad en clima frío", 0},
            {2, "virus", "Transmisión aérea 2", "infeccion", 10, "+15 infectividad en clima frío", 1},
            {3, "virus", "Transmisión por gotas", "infeccion", 7, "+10 densidad urbana", 0},
            {4, "virus", "Portadores asintomáticos", "infeccion", 15, "Retrasa detección del país 2 días", 0},
            {5, "virus", "Vector mosquito (dengue-like)", "infeccion", 12, "+infectividad en tierras bajas cálidas", 0},
            {6, "virus", "Resistencia al frío", "resistencia", 5, "Vive más fuera del huésped", 0},
            {7, "virus", "Resistencia al calor", "resistencia", 5, "Alterna con frío", 0},
            {8, "virus", "Evasión del sistema inmune", "resistencia", 20, "-20 efectividad de la cura", 0},
            {9, "virus", "Resistencia a antivirales", "resistencia", 15, "Cura 30% más lenta", 8},
            {10, "virus", "Resistencia a UV", "resistencia", 6, "Aguanta espacios abiertos", 0},
            {11, "virus", "Síntomas respiratorios", "letalidad", 8, "Muertes +5%", 0},
            {12, "virus", "Tormenta de citoquinas", "letalidad", 20, "Muertes +15%", 11},
            {13, "virus", "Necrosis tisular", "letalidad", 18, "Muertes +12%", 0},
            {14, "virus", "Daño neurológico", "letalidad", 16, "Muertes +10%", 0},
            {15, "virus", "Fallo multi-órgano", "letalidad", 25, "Muertes +20%", 12},
            {16, "bacteria", "Vía agua contaminada", "infeccion", 7, "+infectividad si higiene < 3", 0},
            {17, "bacteria", "Vía alimentos", "infeccion", 7, "+infectividad por rutas comerciales", 0},
            {18, "bacteria", "Vía aire (tuberculosis-like)", "infeccion", 12, "+infectividad en densidad alta", 0},
            {19, "bacteria", "Contagio por contacto", "infeccion", 5, "+infectividad base", 0},
            {20, "bacteria", "Formación de esporas", "infeccion", 15, "Sobrevive meses fuera del huésped", 0},
            {21, "bacteria", "Resistencia a desinfectantes", "resistencia", 10, "Medidas de higiene -30% efectivas", 0},
            {22, "bacteria", "Resistencia a antibióticos 1", "resistencia", 15, "Cura 25% más lenta", 0},
            {23, "bacteria", "Resistencia a antibióticos 2 (MDR)", "resistencia", 25, "Cura 50% más lenta", 22},
            {24, "bacteria", "Transferencia horizontal de genes", "resistencia", 20, "Hereda rasgos de otras cepas", 0},
            {25, "bacteria", "Biofilm", "resistencia", 12, "Resiste tratamientos locales", 0},
            {26, "bacteria", "Toxina leve", "letalidad", 8, "Muertes +5%", 0},
            {27, "bacteria", "Toxina grave", "letalidad", 18, "Muertes +15%", 26},
            {28, "bacteria", "Sepsis", "letalidad", 22, "Muertes +18%", 0},
            {29, "bacteria", "Daño pulmonar crónico", "letalidad", 15, "Muertes acumuladas +10%", 0},
            {30, "bacteria", "Perforación intestinal", "letalidad", 17, "Muertes +12%", 16},
            {31, "hongo", "Esporas aéreas", "infeccion", 10, "+infectividad base", 0},
            {32, "hongo", "Esporas resistentes en suelo", "infeccion", 8, "Infecta por tierra", 0},
            {33, "hongo", "Infección por contacto", "infeccion", 6, "+infectividad densidad", 0},
            {34, "hongo", "Propagación por humedad", "infeccion", 12, "+20 infectividad en clima húmedo", 0},
            {35, "hongo", "Oportunismo en inmunodeprimidos", "infeccion", 15, "Ignora parte de la cura inicial", 0},
            {36, "hongo", "Resistencia a antifúngicos", "resistencia", 20, "Cura 40% más lenta", 0},
            {37, "hongo", "Resistencia a sequía", "resistencia", 8, "Sobrevive en zonas secas", 0},
            {38, "hongo", "Resistencia al frío", "resistencia", 10, "Expande rango climático", 0},
            {39, "hongo", "Esporas durmientes", "resistencia", 15, "Rebrote tras aparente cura", 0},
            {40, "hongo", "Evasión inmune", "resistencia", 18, "-15 efectividad de defensas", 0},
            {41, "hongo", "Infección sistémica", "letalidad", 20, "Muertes +15%", 0},
            {42, "hongo", "Daño pulmonar", "letalidad", 15, "Muertes +10%", 31},
            {43, "hongo", "Afectación ocular / cerebral", "letalidad", 22, "Muertes +18%", 41},
            {44, "hongo", "Candidemia (sangre)", "letalidad", 18, "Muertes +12%", 0},
            {45, "hongo", "Aspergilosis invasiva", "letalidad", 20, "Muertes +15%", 31},
            {46, "parasito", "Vector mosquito", "infeccion", 10, "+infectividad en tierras bajas cálidas", 0},
            {47, "parasito", "Vector chinche", "infeccion", 10, "+infectividad en zonas rurales", 0},
            {48, "parasito", "Vía agua (helmintos)", "infeccion", 8, "+infectividad si higiene < 3", 0},
            {49, "parasito", "Ciclo multi-hospedero", "infeccion", 15, "+rango de contagio", 0},
            {50, "parasito", "Resistencia a altitud", "infeccion", 15, "Infecta montaña (Grenoble, Saint-Étienne)", 0},
            {51, "parasito", "Evasión inmune crónica", "resistencia", 20, "Dura años dentro del huésped", 0},
            {52, "parasito", "Resistencia a antiparasitarios 1", "resistencia", 15, "Cura 25% más lenta", 0},
            {53, "parasito", "Resistencia a antiparasitarios 2", "resistencia", 25, "Cura 50% más lenta", 52},
            {54, "parasito", "Resistencia al control de vector", "resistencia", 18, "Medidas de fumigación -40%", 0},
            {55, "parasito", "Quistes durmientes", "resistencia", 12, "Resurge tras cura", 0},
            {56, "parasito", "Anemia grave", "letalidad", 10, "Muertes +6%", 0},
            {57, "parasito", "Daño hepático", "letalidad", 15, "Muertes +10%", 0},
            {58, "parasito", "Daño cardíaco (Chagas-like)", "letalidad", 20, "Muertes +15%", 47},
            {59, "parasito", "Daño cerebral", "letalidad", 22, "Muertes +18%", 0},
            {60, "parasito", "Fase aguda letal", "letalidad", 18, "Muertes concentradas al inicio", 0},
    };

    // =====================================================================
    //  Armado de partidas
    // =====================================================================

    private EstadoJuego nuevaPartida(String tipo) {
        Partida p = new Partida(1L, "test", "activa", 0, 0, null, LocalDateTime.now(), null, 0.0, 0);
        List<EstadoCiudad> estados = new ArrayList<>();
        for (int i = 0; i < CIUDADES.length; i++) {
            Object[] d = CIUDADES[i];
            Ciudad c = new Ciudad((Integer) d[0], (String) d[1], 0.0, 0.0, (Integer) d[2], (String) d[3],
                    (Integer) d[4], (Integer) d[5], (Integer) d[6], (Integer) d[7], (Integer) d[8], (Integer) d[9], "test");
            estados.add(new EstadoCiudad(p, c, 0, 0, 0, 0, false, LocalDateTime.now()));
        }
        List<Ruta> rutas = new ArrayList<>();
        for (Object[] r : RUTAS) rutas.add(new Ruta((Integer) r[0], (Integer) r[1], (String) r[2]));

        EstadoJuego e = new EstadoJuego(p, GameLoop.crearAgente(tipo), estados, rutas);
        e.getCatalogoMutaciones().addAll(catalogo(tipo));
        return e;
    }

    /** Las 15 mutaciones reales del agente, con su árbol de requisitos (mismos ids, costos y efectos que la BD). */
    static List<Mutacion> catalogo(String tipo) {
        Map<Integer, Mutacion> porId = new LinkedHashMap<>();
        for (Object[] d : MUTACIONES) {
            if (!tipo.equals(d[1])) continue;
            Mutacion previa = porId.get((Integer) d[6]);
            porId.put((Integer) d[0], new Mutacion((Integer) d[0], null, (String) d[2], (String) d[3],
                    (Integer) d[4], (String) d[5], previa));
        }
        return new ArrayList<>(porId.values());
    }

    // =====================================================================
    //  Jugadores automáticos
    // =====================================================================

    /** Orden de compra: qué clase prefiere el jugador (las demás después). */
    enum Estrategia {
        NADA(List.of()),
        BUENA(List.of("infeccion", "resistencia", "letalidad")),
        RESISTENCIA_PRIMERO(List.of("resistencia", "infeccion", "letalidad")),
        LETALIDAD_PRIMERO(List.of("letalidad", "infeccion", "resistencia")),
        /** Como un jugador que compra lo más barato que pueda, sin plan. */
        BARATA(List.of());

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
        if (estrategia == Estrategia.BARATA) {
            while (true) {
                Mutacion barata = null;
                for (Mutacion m : e.getCatalogoMutaciones()) {
                    if (loop.motivoNoComprable(e, m) == null && (barata == null || m.getCosto() < barata.getCosto())) barata = m;
                }
                if (barata == null) return;
                loop.comprarMutacion(e, barata);
            }
        }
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

    /** Victorias en n partidas de un agente con una estrategia. */
    private int victorias(String tipo, Estrategia estrategia, int n) {
        int v = 0;
        for (long semilla = 5000; semilla < 5000 + n; semilla++) {
            Partida_ p = jugar(tipo, semilla, estrategia, semilla % 2 == 0 ? 1 : 3);
            if (GameLoop.VICTORIA.equals(p.resultado())) v++;
        }
        return v;
    }

    /**
     * Meta de balance: con la mejor estrategia de cada agente se gana ~50 % de las partidas,
     * y comprando lo más barato sin plan se gana bastante menos.
     */
    @Test
    void conLaMejorEstrategiaSeGanaLaMitad() {
        int n = 100;
        for (String tipo : AGENTES) {
            int mejor = 0;
            Estrategia cual = null;
            for (Estrategia est : List.of(Estrategia.BUENA, Estrategia.RESISTENCIA_PRIMERO, Estrategia.LETALIDAD_PRIMERO)) {
                int v = victorias(tipo, est, n);
                if (v > mejor) { mejor = v; cual = est; }
            }
            int sinPlan = victorias(tipo, Estrategia.BARATA, n);
            System.out.printf("%-9s mejor estrategia %-19s gana %d %% | sin plan gana %d %%%n", tipo, cual, mejor, sinPlan);
            assertTrue(mejor >= 40 && mejor <= 62, tipo + " con su mejor estrategia debería ganar ~50 %, ganó " + mejor + " %");
            assertTrue(sinPlan < mejor - 10, tipo + ": jugar sin plan no debería rendir casi igual que la mejor estrategia");
        }
    }

    /** Sin comprar mutaciones casi nunca se gana (solo con suerte, por las mutaciones espontáneas). */
    @Test
    void sinComprarNadaCasiNuncaSeGana() {
        for (String tipo : AGENTES) {
            int v = victorias(tipo, Estrategia.NADA, 100);
            System.out.printf("%-9s sin comprar nada gana %d %%%n", tipo, v);
            assertTrue(v <= 10, tipo + " sin mutaciones no debería ganar casi nunca, ganó " + v + " %");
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

        // El porcentaje del texto se usa: "Muertes +20%" (Fallo multi-órgano) multiplica la letalidad por 1,2
        assertEquals(1.2, EfectosMutaciones.de(List.of(porId.get(15))).getLetalidad(), 1e-9);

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
        Mutacion segunda = tienda.get(1);   // requiere la primera y cuesta 10

        assertEquals("Primero necesitas la mutación previa", loop.motivoNoComprable(e, segunda));
        assertNull(loop.motivoNoComprable(e, primera));
        loop.comprarMutacion(e, primera);
        assertEquals(SistemaPuntos.PUNTOS_INICIALES - primera.getCosto(), e.getPartida().getPuntos());
        assertEquals("Ya tienes esta mutación", loop.motivoNoComprable(e, primera));
        assertEquals("Puntos insuficientes", loop.motivoNoComprable(e, segunda));
    }
}
