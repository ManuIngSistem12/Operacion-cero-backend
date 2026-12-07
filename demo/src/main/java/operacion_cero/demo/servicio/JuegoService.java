package operacion_cero.demo.servicio;

import operacion_cero.demo.config.CacheConfig;
import operacion_cero.demo.dto.*;
import operacion_cero.demo.excepcion.NoEncontradoException;
import operacion_cero.demo.excepcion.ReglaJuegoException;
import operacion_cero.demo.excepcion.SolicitudInvalidaException;
import operacion_cero.demo.logica.EstadoJuego;
import operacion_cero.demo.logica.GameLoop;
import operacion_cero.demo.modelos.*;
import operacion_cero.demo.repositorio.neo4j.CiudadNeo4jRepository;
import operacion_cero.demo.repositorio.neo4j.MutacionNeo4jRepository;
import operacion_cero.demo.repositorio.postgres.*;
import operacion_cero.demo.repositorio.redis.CacheService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Todo lo que CAMBIA la partida: crearla, avanzar un día y comprar una mutación.
 *
 * Patrón de cada operación:  cargar de las BDs -> llamar al motor de Manu (GameLoop) -> guardar -> invalidar caché.
 * El motor solo modifica objetos en memoria (EstadoJuego); guardar es responsabilidad de este servicio.
 */
@Service
public class JuegoService {

    private static final Logger log = LoggerFactory.getLogger(JuegoService.class);
    private static final String JUGADOR_POR_DEFECTO = "Jugador";

    private final GameLoop gameLoop;
    private final PartidaRepository partidaRepo;
    private final JugadorRepository jugadorRepo;
    private final AgenteRepository agenteRepo;
    private final CiudadRepository ciudadRepo;
    private final EnfermedadRepository enfermedadRepo;
    private final EstadoCiudadRepository estadoRepo;
    private final EventoPartidaRepository eventoRepo;
    private final MutacionRepository mutacionRepo;
    private final MutacionAdquiridaRepository adquiridaRepo;
    private final HistorialDiaRepository historialDiaRepo;
    private final HistorialCiudadRepository historialCiudadRepo;
    private final CiudadNeo4jRepository ciudadNeo4j;
    private final MutacionNeo4jRepository mutacionNeo4j;
    private final GrafoService grafo;
    private final ConsultaService consultas;
    private final CacheService cache;

    public JuegoService(GameLoop gameLoop, PartidaRepository partidaRepo, JugadorRepository jugadorRepo,
                        AgenteRepository agenteRepo, CiudadRepository ciudadRepo, EnfermedadRepository enfermedadRepo,
                        EstadoCiudadRepository estadoRepo, EventoPartidaRepository eventoRepo,
                        MutacionRepository mutacionRepo, MutacionAdquiridaRepository adquiridaRepo,
                        HistorialDiaRepository historialDiaRepo, HistorialCiudadRepository historialCiudadRepo,
                        CiudadNeo4jRepository ciudadNeo4j, MutacionNeo4jRepository mutacionNeo4j,
                        GrafoService grafo, ConsultaService consultas, CacheService cache) {
        this.gameLoop = gameLoop;
        this.partidaRepo = partidaRepo;
        this.jugadorRepo = jugadorRepo;
        this.agenteRepo = agenteRepo;
        this.ciudadRepo = ciudadRepo;
        this.enfermedadRepo = enfermedadRepo;
        this.estadoRepo = estadoRepo;
        this.eventoRepo = eventoRepo;
        this.mutacionRepo = mutacionRepo;
        this.adquiridaRepo = adquiridaRepo;
        this.historialDiaRepo = historialDiaRepo;
        this.historialCiudadRepo = historialCiudadRepo;
        this.ciudadNeo4j = ciudadNeo4j;
        this.mutacionNeo4j = mutacionNeo4j;
        this.grafo = grafo;
        this.consultas = consultas;
        this.cache = cache;
    }

    // =====================================================================
    //  POST /api/partidas
    // =====================================================================

    /** Día 0: crea jugador (si no existe), partida, enfermedad, las 20 ciudades en 0 y el paciente cero. */
    @Transactional
    public PartidaDto crearPartida(CrearPartidaRequest req) {
        if (req == null || req.nombre() == null || req.nombre().isBlank()) {
            throw new SolicitudInvalidaException("Falta el nombre de la enfermedad");
        }
        if (req.nombre().length() > 100) {
            throw new SolicitudInvalidaException("El nombre no puede pasar de 100 caracteres");
        }
        if (req.tipo() == null) throw new SolicitudInvalidaException("Falta el tipo de enfermedad");
        if (req.ciudadId() == null) throw new SolicitudInvalidaException("Falta la ciudad del paciente cero");

        String nombre = req.nombre().trim();
        Agente agente = agenteRepo.findByTipo(req.tipo().trim().toLowerCase())
                .orElseThrow(() -> new SolicitudInvalidaException(
                        "Tipo de enfermedad inválido: usa virus, bacteria, hongo o parasito"));
        if (!ciudadRepo.existsById(req.ciudadId())) {
            throw new SolicitudInvalidaException("No existe la ciudad " + req.ciudadId());
        }
        LocalDateTime ahora = LocalDateTime.now();

        // 1) PostgreSQL: jugador, partida y enfermedad
        Jugador jugador = buscarOCrearJugador(req.jugadorNombre(), ahora);
        Partida partida = partidaRepo.save(
                new Partida(null, nombre, "activa", 0, 0, jugador, ahora, null, 0.0, 0));
        Enfermedad enfermedad = enfermedadRepo.save(new Enfermedad(null, nombre, agente, partida, ahora));

        List<EstadoCiudad> ciudades = new ArrayList<>();
        for (Ciudad c : ciudadRepo.findAllByOrderByIdAsc()) {
            ciudades.add(new EstadoCiudad(partida, c, 0, 0, 0, 0, false, ahora));
        }

        // 2) Motor: puntos iniciales y paciente cero (las rutas no hacen falta en el día 0)
        EstadoJuego estado = new EstadoJuego(partida, GameLoop.crearAgente(agente.getTipo()), ciudades, Map.of());
        gameLoop.iniciar(estado, req.ciudadId());

        // 3) Guardar el día 0
        estadoRepo.saveAll(ciudades);
        partidaRepo.save(partida);
        guardarHistorial(estado, 0);

        // 4) Neo4j: nodo de la enfermedad conectado a su agente y a la ciudad del paciente cero
        mutacionNeo4j.crearEnfermedad(partida.getId(), enfermedad.getId(), nombre, agente.getTipo(), req.ciudadId());

        log.info("Partida {} creada: '{}' ({}) con paciente cero en la ciudad {}",
                partida.getId(), nombre, agente.getTipo(), req.ciudadId());
        return consultas.estado(partida.getId());
    }

    // =====================================================================
    //  POST /api/partidas/{id}/dia
    // =====================================================================

    /**
     * Un turno completo. Al terminar se invalidan (después del commit) el estado, el mapa y las noticias
     * de esta partida; y, si el país puso ciudades en cuarentena, los vecinos de esas ciudades.
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.PARTIDA, key = "#partidaId"),
            @CacheEvict(cacheNames = CacheConfig.MAPA, key = "#partidaId"),
            @CacheEvict(cacheNames = CacheConfig.EVENTOS, key = "#partidaId")})
    public DiaDto avanzarDia(Long partidaId) {
        Partida partida = buscarPartida(partidaId);
        Enfermedad enfermedad = buscarEnfermedad(partidaId);
        EstadoJuego estado = cargarEstado(partida, enfermedad);
        Set<Integer> cerradasAntes = ciudadesCerradas(estado);

        // Motor de Manu: propagar -> el país reacciona -> puntos -> ¿victoria o derrota?
        GameLoop.ResultadoDia resultado = gameLoop.avanzarDia(estado);

        // EstadoJuego tiene su propia copia de la cura y la alerta: se pasan a la entidad para guardarlas.
        partida.setProgresoCura(estado.getProgresoCura());
        partida.setNivelAlerta(estado.getNivelAlerta());

        // PostgreSQL
        partidaRepo.save(partida);
        estadoRepo.saveAll(estado.getCiudades());
        eventoRepo.saveAll(resultado.eventos());
        guardarHistorial(estado, resultado.puntosGanados());

        // Neo4j + Redis: las nuevas cuarentenas cierran rutas en el grafo y vuelven viejos esos vecinos
        for (EstadoCiudad ec : estado.getCiudades()) {
            int ciudadId = ec.getCiudad().getId();
            if (Boolean.TRUE.equals(ec.getCerrada()) && !cerradasAntes.contains(ciudadId)) {
                ciudadNeo4j.registrarCuarentena(partidaId, ciudadId, partida.getDia());
                cache.invalidarVecinos(partidaId, ciudadId, estado.vecinosDe(ciudadId));
            }
        }

        log.info("Partida {}: día {} -> +{} infectados, +{} muertes, {} puntos, cura {}%, resultado {}",
                partidaId, resultado.dia(), resultado.nuevosInfectados(), resultado.nuevasMuertes(),
                resultado.puntosTotales(), String.format("%.1f", resultado.progresoCura()), resultado.resultado());
        return DiaDto.desde(partidaId, resultado);
    }

    // =====================================================================
    //  POST /api/partidas/{id}/mutaciones/{mutacionId}
    // =====================================================================

    /** Compra una mutación. Invalida el estado (cambian los puntos) y el panel de mutaciones de la partida. */
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.PARTIDA, key = "#partidaId"),
            @CacheEvict(cacheNames = CacheConfig.MUTACIONES, key = "#partidaId")})
    public CompraDto comprarMutacion(Long partidaId, Integer mutacionId) {
        Partida partida = buscarPartida(partidaId);
        Enfermedad enfermedad = buscarEnfermedad(partidaId);
        if (!"activa".equals(partida.getEstado())) {
            throw new ReglaJuegoException("La partida ya terminó");
        }

        Mutacion mutacion = mutacionRepo.findConAgente(mutacionId)
                .orElseThrow(() -> new NoEncontradoException("No existe la mutación " + mutacionId));
        if (!mutacion.getAgente().getId().equals(enfermedad.getAgente().getId())) {
            throw new ReglaJuegoException("Esa mutación no es de un " + enfermedad.getAgente().getTipo());
        }

        // Para comprar, el motor solo necesita la partida (puntos) y las mutaciones que ya tiene.
        EstadoJuego estado = new EstadoJuego(partida, GameLoop.crearAgente(enfermedad.getAgente().getTipo()),
                List.of(), Map.of());
        estado.getMutaciones().addAll(adquiridaRepo.findMutacionesDeEnfermedad(enfermedad.getId()));

        String motivo = gameLoop.motivoNoComprable(estado, mutacion);
        if (motivo != null) throw new ReglaJuegoException(motivo);
        gameLoop.comprarMutacion(estado, mutacion);   // descuenta los puntos de la partida

        // PostgreSQL
        partidaRepo.save(partida);
        adquiridaRepo.save(new MutacionAdquirida(enfermedad, mutacion, partida.getDia()));

        // Neo4j: (:Enfermedad)-[:ADQUIRIO {dia, orden}]->(:Mutacion)
        mutacionNeo4j.registrarMutacion(partidaId, mutacionId, partida.getDia());

        log.info("Partida {}: compra la mutación {} '{}' por {} puntos (quedan {})",
                partidaId, mutacionId, mutacion.getNombre(), mutacion.getCosto(), partida.getPuntos());
        return new CompraDto(partidaId, mutacionId, mutacion.getNombre(), mutacion.getCosto(),
                partida.getPuntos(), partida.getDia());
    }

    // =====================================================================
    //  Auxiliares
    // =====================================================================

    /**
     * Arma el EstadoJuego que necesita el motor:
     *  - partida, ciudades (con su Ciudad) y mutaciones compradas -> PostgreSQL
     *  - rutas y cuáles están cerradas                            -> Neo4j (a través de la caché "vecinos")
     *  - cura, alerta y puntos parciales                           -> columnas de partidas / historial_dias
     */
    private EstadoJuego cargarEstado(Partida partida, Enfermedad enfermedad) {
        Long partidaId = partida.getId();
        List<EstadoCiudad> ciudades = estadoRepo.findByPartidaConCiudad(partidaId);

        Map<Integer, Set<Integer>> rutas = new HashMap<>();
        List<int[]> rutasCerradas = new ArrayList<>();
        for (EstadoCiudad ec : ciudades) {
            int ciudadId = ec.getCiudad().getId();
            Set<Integer> vecinos = new HashSet<>();
            for (VecinoDto v : grafo.vecinos(partidaId, ciudadId).vecinos()) {   // caché "vecinos"
                vecinos.add(v.ciudadId());
                if ("cerrada".equals(v.estado())) rutasCerradas.add(new int[]{ciudadId, v.ciudadId()});
            }
            rutas.put(ciudadId, vecinos);
        }

        EstadoJuego estado = new EstadoJuego(partida, GameLoop.crearAgente(enfermedad.getAgente().getTipo()),
                ciudades, rutas);
        for (int[] r : rutasCerradas) estado.cerrarRuta(r[0], r[1]);
        estado.getMutaciones().addAll(adquiridaRepo.findMutacionesDeEnfermedad(enfermedad.getId()));
        estado.setProgresoCura(partida.getProgresoCura());
        estado.setNivelAlerta(partida.getNivelAlerta());
        estado.setPuntosParciales(historialDiaRepo.findFirstByPartidaIdOrderByDiaDesc(partidaId)
                .map(HistorialDia::getPuntosParciales)
                .orElse(0.0));
        return estado;
    }

    /** Guarda la foto del día: una fila en historial_dias y una por ciudad en historial_ciudades. */
    private void guardarHistorial(EstadoJuego estado, int puntosGanados) {
        Partida p = estado.getPartida();
        long sanos = 0, infectados = 0, muertos = 0, recuperados = 0;
        List<HistorialCiudad> filas = new ArrayList<>();
        for (EstadoCiudad ec : estado.getCiudades()) {
            int sanosCiudad = CiudadEstadoDto.sanos(ec);
            sanos += sanosCiudad;
            infectados += ec.getInfectados();
            muertos += ec.getMuertos();
            recuperados += ec.getRecuperados();
            filas.add(new HistorialCiudad(p.getId(), ec.getCiudad().getId(), p.getDia(), sanosCiudad,
                    ec.getInfectados(), ec.getMuertos(), ec.getRecuperados(), ec.getNivelContagio(),
                    ec.getCerrada()));
        }
        historialDiaRepo.save(new HistorialDia(p.getId(), p.getDia(), sanos, infectados, muertos, recuperados,
                puntosGanados, p.getPuntos(), estado.getProgresoCura(), estado.getNivelAlerta(),
                estado.getPuntosParciales(), LocalDateTime.now()));
        historialCiudadRepo.saveAll(filas);
    }

    private Set<Integer> ciudadesCerradas(EstadoJuego estado) {
        Set<Integer> ids = new HashSet<>();
        for (EstadoCiudad ec : estado.getCiudades()) {
            if (Boolean.TRUE.equals(ec.getCerrada())) ids.add(ec.getCiudad().getId());
        }
        return ids;
    }

    private Jugador buscarOCrearJugador(String nombre, LocalDateTime ahora) {
        String limpio = (nombre == null || nombre.isBlank()) ? JUGADOR_POR_DEFECTO : nombre.trim();
        if (limpio.length() > 80) throw new SolicitudInvalidaException("El nombre del jugador es muy largo");
        return jugadorRepo.findFirstByNombreIgnoreCase(limpio)
                .orElseGet(() -> jugadorRepo.save(new Jugador(null, limpio, ahora)));
    }

    private Partida buscarPartida(Long partidaId) {
        return partidaRepo.findById(partidaId)
                .orElseThrow(() -> new NoEncontradoException("No existe la partida " + partidaId));
    }

    private Enfermedad buscarEnfermedad(Long partidaId) {
        return enfermedadRepo.findByPartidaConAgente(partidaId)
                .orElseThrow(() -> new NoEncontradoException("La partida " + partidaId + " no tiene enfermedad"));
    }
}
