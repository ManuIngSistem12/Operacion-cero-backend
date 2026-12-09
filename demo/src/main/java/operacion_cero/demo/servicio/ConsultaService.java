package operacion_cero.demo.servicio;

import operacion_cero.demo.config.CacheConfig;
import operacion_cero.demo.dto.*;
import operacion_cero.demo.excepcion.NoEncontradoException;
import operacion_cero.demo.logica.GameLoop;
import operacion_cero.demo.modelos.*;
import operacion_cero.demo.repositorio.neo4j.CiudadNeo4jRepository;
import operacion_cero.demo.repositorio.neo4j.MutacionNeo4jRepository;
import operacion_cero.demo.repositorio.postgres.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Todo lo que la interfaz LEE. Las consultas que el frontend repite constantemente (estado, mapa,
 * eventos, mutaciones) llevan @Cacheable: se leen de Redis y solo se consulta la BD si no están.
 * Las que se piden pocas veces (historial, evolución, catálogos) van directo a la BD.
 */
@Service
@Transactional(readOnly = true)
public class ConsultaService {

    private static final Logger log = LoggerFactory.getLogger(ConsultaService.class);
    private static final List<String> TIPOS_FIN = List.of(GameLoop.VICTORIA, GameLoop.DERROTA);

    private final PartidaRepository partidaRepo;
    private final EnfermedadRepository enfermedadRepo;
    private final EstadoCiudadRepository estadoRepo;
    private final EventoPartidaRepository eventoRepo;
    private final CiudadRepository ciudadRepo;
    private final AgenteRepository agenteRepo;
    private final HistorialDiaRepository historialDiaRepo;
    private final HistorialCiudadRepository historialCiudadRepo;
    private final MutacionNeo4jRepository mutacionNeo4j;
    private final CiudadNeo4jRepository ciudadNeo4j;
    private final GrafoService grafo;

    public ConsultaService(PartidaRepository partidaRepo, EnfermedadRepository enfermedadRepo,
                           EstadoCiudadRepository estadoRepo, EventoPartidaRepository eventoRepo,
                           CiudadRepository ciudadRepo, AgenteRepository agenteRepo,
                           HistorialDiaRepository historialDiaRepo, HistorialCiudadRepository historialCiudadRepo,
                           MutacionNeo4jRepository mutacionNeo4j, CiudadNeo4jRepository ciudadNeo4j,
                           GrafoService grafo) {
        this.partidaRepo = partidaRepo;
        this.enfermedadRepo = enfermedadRepo;
        this.estadoRepo = estadoRepo;
        this.eventoRepo = eventoRepo;
        this.ciudadRepo = ciudadRepo;
        this.agenteRepo = agenteRepo;
        this.historialDiaRepo = historialDiaRepo;
        this.historialCiudadRepo = historialCiudadRepo;
        this.mutacionNeo4j = mutacionNeo4j;
        this.ciudadNeo4j = ciudadNeo4j;
        this.grafo = grafo;
    }

    // ===================== Con caché =====================

    /** Estado completo de la partida (indicadores generales del país). */
    @Cacheable(cacheNames = CacheConfig.PARTIDA, key = "#partidaId")
    public PartidaDto estado(Long partidaId) {
        log.info("Caché sin dato -> PostgreSQL: estado de la partida {}", partidaId);
        Partida p = partida(partidaId);
        Enfermedad enf = enfermedad(partidaId);
        List<EstadoCiudad> ciudades = estadoRepo.findByPartidaConCiudad(partidaId);

        long poblacion = 0, sanos = 0, infectados = 0, muertos = 0, recuperados = 0;
        int ciudadesInfectadas = 0, ciudadesCerradas = 0;
        for (EstadoCiudad ec : ciudades) {
            poblacion += ec.getCiudad().getPoblacion();
            sanos += CiudadEstadoDto.sanos(ec);
            infectados += ec.getInfectados();
            muertos += ec.getMuertos();
            recuperados += ec.getRecuperados();
            if (ec.getInfectados() > 0) ciudadesInfectadas++;
            if (Boolean.TRUE.equals(ec.getCerrada())) ciudadesCerradas++;
        }

        return new PartidaDto(p.getId(), p.getNombre(), p.getJugador().getNombre(), enf.getAgente().getTipo(),
                p.getEstado(), resultado(p), p.getDia(), p.getPuntos(), p.getProgresoCura(), p.getNivelAlerta(),
                poblacion, sanos, infectados, muertos, recuperados, ciudadesInfectadas, ciudadesCerradas,
                p.getCreadaEn(), p.getFinalizadaEn());
    }

    /** Las 20 ciudades con sus cifras: lo que pinta el mapa. */
    @Cacheable(cacheNames = CacheConfig.MAPA, key = "#partidaId")
    public MapaDto mapa(Long partidaId) {
        log.info("Caché sin dato -> PostgreSQL: mapa de la partida {}", partidaId);
        Partida p = partida(partidaId);
        List<CiudadEstadoDto> ciudades = estadoRepo.findByPartidaConCiudad(partidaId).stream()
                .map(CiudadEstadoDto::desde)
                .toList();
        return new MapaDto(partidaId, p.getDia(), ciudades);
    }

    /** Últimas 50 noticias del país. */
    @Cacheable(cacheNames = CacheConfig.EVENTOS, key = "#partidaId")
    public EventosDto eventos(Long partidaId) {
        log.info("Caché sin dato -> PostgreSQL: eventos de la partida {}", partidaId);
        partida(partidaId);
        List<EventoDto> eventos = eventoRepo.findTop50ByPartidaIdOrderByDiaDescIdDesc(partidaId).stream()
                .map(EventoDto::desde)
                .toList();
        return new EventosDto(partidaId, eventos);
    }

    /**
     * Panel de mutaciones: TODAS las del agente, marcando cuáles ya tiene y cuáles están disponibles
     * según el grafo. Se guarda sin puntos (ver MutacionesDto); el controlador aplica los puntos actuales.
     */
    @Cacheable(cacheNames = CacheConfig.MUTACIONES, key = "#partidaId")
    public MutacionesDto mutaciones(Long partidaId) {
        log.info("Caché sin dato -> Neo4j: mutaciones de la partida {}", partidaId);
        String tipo = enfermedad(partidaId).getAgente().getTipo();

        ArbolDto arbol = grafo.arbol(tipo);                                             // caché "arbol"
        Set<Integer> disponibles = new HashSet<>(mutacionNeo4j.disponibles(partidaId)); // Neo4j
        Map<Integer, Integer> diaCompra = new HashMap<>();
        for (PasoEvolucionDto paso : mutacionNeo4j.evolucion(partidaId)) {              // Neo4j
            diaCompra.put(paso.mutacionId(), paso.dia());
        }

        List<MutacionDto> lista = arbol.mutaciones().stream()
                .map(n -> new MutacionDto(n.mutacionId(), n.mutacionNombre(), n.clase(), n.costo(), n.efecto(),
                        n.requiereId(), diaCompra.containsKey(n.mutacionId()), diaCompra.get(n.mutacionId()),
                        disponibles.contains(n.mutacionId()), false))
                .toList();
        return new MutacionesDto(partidaId, tipo, null, lista);
    }

    // ===================== Sin caché =====================

    /**
     * Menú de historial: todas las partidas, de la más reciente a la más antigua, con su resultado y sus
     * muertos (para el ranking). Son 3 consultas en total, sin importar cuántas partidas haya:
     * partidas + muertos (GROUP BY) + eventos de fin.
     */
    public List<PartidaResumenDto> partidas() {
        Map<Long, Long> muertos = new HashMap<>();
        for (EstadoCiudadRepository.MuertosPorPartida fila : estadoRepo.muertosPorPartida()) {
            muertos.put(fila.getPartidaId(), fila.getMuertos());
        }
        Map<Long, String> finales = new HashMap<>();
        for (EventoPartidaRepository.FinDePartida fila : eventoRepo.findFinales(TIPOS_FIN)) {
            finales.put(fila.getPartidaId(), fila.getTipo());
        }

        return enfermedadRepo.findTodasConPartida().stream()
                .map(e -> {
                    Partida p = e.getPartida();
                    return new PartidaResumenDto(p.getId(), p.getNombre(), p.getJugador().getNombre(),
                            e.getAgente().getTipo(), p.getEstado(), resultado(p.getEstado(), finales.get(p.getId())),
                            p.getDia(), p.getPuntos(), p.getProgresoCura(), muertos.getOrDefault(p.getId(), 0L),
                            p.getCreadaEn(), p.getFinalizadaEn());
                })
                .toList();
    }

    /** Cadena de contagio de la partida (Neo4j): por qué ruta y en qué día llegó la enfermedad a cada ciudad. */
    public List<ContagioDto> contagios(Long partidaId) {
        partida(partidaId);
        return ciudadNeo4j.contagios(partidaId);
    }

    /** Evolución de la enfermedad en el grafo: mutaciones en el orden en que se compraron. */
    public EvolucionDto evolucion(Long partidaId) {
        Enfermedad enf = enfermedad(partidaId);
        return new EvolucionDto(partidaId, enf.getNombre(), enf.getAgente().getTipo(),
                mutacionNeo4j.evolucion(partidaId));
    }

    /** Todas las rutas del mapa con su estado en la partida (usa la caché "vecinos" de cada ciudad). */
    public List<RutaDto> rutas(Long partidaId) {
        partida(partidaId);
        List<RutaDto> rutas = new ArrayList<>();
        for (Ciudad c : ciudadRepo.findAllByOrderByIdAsc()) {
            for (VecinoDto v : grafo.vecinos(partidaId, c.getId()).vecinos()) {
                if (c.getId() < v.ciudadId()) {   // cada ruta está guardada en los dos sentidos: se toma una vez
                    rutas.add(new RutaDto(c.getId(), v.ciudadId(), v.tipoRuta(), v.estado(), v.flujo()));
                }
            }
        }
        return rutas;
    }

    public VecinosDto vecinos(Long partidaId, Integer ciudadId) {
        partida(partidaId);
        if (!ciudadRepo.existsById(ciudadId)) throw new NoEncontradoException("No existe la ciudad " + ciudadId);
        return grafo.vecinos(partidaId, ciudadId);
    }

    public List<HistorialDiaDto> historial(Long partidaId) {
        partida(partidaId);
        return historialDiaRepo.findByPartidaIdOrderByDiaAsc(partidaId).stream()
                .map(HistorialDiaDto::desde)
                .toList();
    }

    public List<HistorialCiudadDto> historialCiudad(Long partidaId, Integer ciudadId) {
        partida(partidaId);
        return historialCiudadRepo.findByPartidaIdAndCiudadIdOrderByDiaAsc(partidaId, ciudadId).stream()
                .map(HistorialCiudadDto::desde)
                .toList();
    }

    public List<CiudadDto> ciudades() {
        return ciudadRepo.findAllByOrderByIdAsc().stream()
                .map(c -> new CiudadDto(c.getId(), c.getNombre(), c.getLatitud(), c.getLongitud(), c.getPoblacion(),
                        c.getClima(), c.getHumedad(), c.getAltitud(), c.getDensidad(), c.getHigiene(),
                        c.getAguaPotable(), c.getSalud(), c.getRegion()))
                .toList();
    }

    public List<AgenteDto> agentes() {
        return agenteRepo.findAllByOrderByIdAsc().stream()
                .map(a -> new AgenteDto(a.getId(), a.getTipo(), a.getVelocidadMutacion(), a.getInfectividadBase(),
                        a.getLetalidadBase(), a.getResistenciaBase(), a.getClimaFavorable(), a.getTratamiento()))
                .toList();
    }

    // ===================== Auxiliares =====================

    private Partida partida(Long partidaId) {
        return partidaRepo.findById(partidaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la partida " + partidaId));
    }

    private Enfermedad enfermedad(Long partidaId) {
        return enfermedadRepo.findByPartidaConAgente(partidaId)
                .orElseThrow(() -> new NoEncontradoException("La partida " + partidaId + " no existe o no tiene enfermedad"));
    }

    /** "en_curso", "victoria" o "derrota". El motor deja el resultado como un evento del último día. */
    private String resultado(Partida p) {
        if (!"finalizada".equals(p.getEstado())) return GameLoop.EN_CURSO;
        return resultado(p.getEstado(), eventoRepo.findFirstByPartidaIdAndTipoInOrderByIdDesc(p.getId(), TIPOS_FIN)
                .map(EventoPartida::getTipo)
                .orElse(null));
    }

    /** La misma regla, cuando el evento de fin ya se consultó (null si la partida no tiene). */
    private static String resultado(String estadoPartida, String tipoEventoFin) {
        if (!"finalizada".equals(estadoPartida)) return GameLoop.EN_CURSO;
        return tipoEventoFin != null ? tipoEventoFin : "finalizada";
    }
}
