package operacion_cero.demo.controlador;

import operacion_cero.demo.dto.*;
import operacion_cero.demo.servicio.ConsultaService;
import operacion_cero.demo.servicio.JuegoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API de la partida. El controlador no tiene lógica: recibe la petición HTTP, llama al servicio
 * y devuelve un DTO que Spring convierte a JSON. Los errores los traduce ManejadorErrores.
 */
@RestController
@RequestMapping("/api/partidas")
public class PartidaController {

    private final JuegoService juego;
    private final ConsultaService consultas;

    public PartidaController(JuegoService juego, ConsultaService consultas) {
        this.juego = juego;
        this.consultas = consultas;
    }

    /** Nueva partida: {"nombre": "Peste de Lyon", "tipo": "virus", "ciudadId": 3, "jugadorNombre": "Cris"}. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PartidaDto crear(@RequestBody CrearPartidaRequest request) {
        return juego.crearPartida(request);
    }

    /** Historial de partidas (menú). */
    @GetMapping
    public List<PartidaResumenDto> listar() {
        return consultas.partidas();
    }

    /** Estado completo: indicadores del país, puntos, cura, alerta y resultado. [caché "partida"] */
    @GetMapping("/{id}")
    public PartidaDto estado(@PathVariable Long id) {
        return consultas.estado(id);
    }

    /** Avanza un día (turno). */
    @PostMapping("/{id}/dia")
    public DiaDto avanzarDia(@PathVariable Long id) {
        return juego.avanzarDia(id);
    }

    /** Las 20 ciudades con sanos, infectados, muertos y si están cerradas. [caché "mapa"] */
    @GetMapping("/{id}/mapa")
    public MapaDto mapa(@PathVariable Long id) {
        return consultas.mapa(id);
    }

    /** Todas las rutas con su estado en la partida (abierta / cerrada). [caché "vecinos"] */
    @GetMapping("/{id}/rutas")
    public List<RutaDto> rutas(@PathVariable Long id) {
        return consultas.rutas(id);
    }

    /** Vecinos de una ciudad con el estado de cada ruta. [caché "vecinos"] */
    @GetMapping("/{id}/ciudades/{ciudadId}/vecinos")
    public VecinosDto vecinos(@PathVariable Long id, @PathVariable Integer ciudadId) {
        return consultas.vecinos(id, ciudadId);
    }

    /** Historial de una ciudad, día por día. */
    @GetMapping("/{id}/ciudades/{ciudadId}/historial")
    public List<HistorialCiudadDto> historialCiudad(@PathVariable Long id, @PathVariable Integer ciudadId) {
        return consultas.historialCiudad(id, ciudadId);
    }

    /**
     * Panel de mutaciones: todas las del agente con adquirida / disponible / comprable.
     * [cachés "mutaciones" y "partida"]: la lista sale de una caché y los puntos de la otra.
     */
    @GetMapping("/{id}/mutaciones")
    public MutacionesDto mutaciones(@PathVariable Long id) {
        int puntos = consultas.estado(id).puntos();
        return consultas.mutaciones(id).conPuntos(puntos);
    }

    /** Comprar una mutación. */
    @PostMapping("/{id}/mutaciones/{mutacionId}")
    public CompraDto comprar(@PathVariable Long id, @PathVariable Integer mutacionId) {
        return juego.comprarMutacion(id, mutacionId);
    }

    /** Noticias del país, de la más reciente a la más antigua. [caché "eventos"] */
    @GetMapping("/{id}/eventos")
    public EventosDto eventos(@PathVariable Long id) {
        return consultas.eventos(id);
    }

    /** Historial por día (para gráficas): sanos, infectados, muertos, puntos y cura. */
    @GetMapping("/{id}/historial")
    public List<HistorialDiaDto> historial(@PathVariable Long id) {
        return consultas.historial(id);
    }

    /** Evolución de la enfermedad según el grafo de Neo4j. */
    @GetMapping("/{id}/evolucion")
    public EvolucionDto evolucion(@PathVariable Long id) {
        return consultas.evolucion(id);
    }

    /** Cadena de contagio según el grafo de Neo4j: de qué ciudad a cuál saltó, por qué ruta y qué día. */
    @GetMapping("/{id}/contagios")
    public List<ContagioDto> contagios(@PathVariable Long id) {
        return consultas.contagios(id);
    }
}
