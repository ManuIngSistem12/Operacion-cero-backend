package operacion_cero.demo.servicio;

import operacion_cero.demo.config.CacheConfig;
import operacion_cero.demo.dto.ArbolDto;
import operacion_cero.demo.dto.NodoMutacionDto;
import operacion_cero.demo.dto.VecinosDto;
import operacion_cero.demo.modelos.Mutacion;
import operacion_cero.demo.repositorio.neo4j.CiudadNeo4jRepository;
import operacion_cero.demo.repositorio.neo4j.MutacionNeo4jRepository;
import operacion_cero.demo.repositorio.postgres.MutacionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lecturas de Neo4j que se repiten mucho, con caché en Redis.
 * Si la clave está en Redis, el método NI SE EJECUTA: Spring devuelve directamente lo guardado.
 */
@Service
public class GrafoService {

    private static final Logger log = LoggerFactory.getLogger(GrafoService.class);

    private final CiudadNeo4jRepository ciudadNeo4j;
    private final MutacionNeo4jRepository mutacionNeo4j;
    private final MutacionRepository mutacionRepo;

    public GrafoService(CiudadNeo4jRepository ciudadNeo4j, MutacionNeo4jRepository mutacionNeo4j,
                        MutacionRepository mutacionRepo) {
        this.ciudadNeo4j = ciudadNeo4j;
        this.mutacionNeo4j = mutacionNeo4j;
        this.mutacionRepo = mutacionRepo;
    }

    /**
     * Vecinos de una ciudad en una partida. Es la consulta más repetida: el motor la necesita para las
     * 20 ciudades en CADA día. Clave "partidaId:ciudadId"; se invalida cuando hay una cuarentena.
     */
    @Cacheable(cacheNames = CacheConfig.VECINOS,
            key = "T(operacion_cero.demo.repositorio.redis.CacheService).claveVecinos(#partidaId, #ciudadId)")
    public VecinosDto vecinos(Long partidaId, Integer ciudadId) {
        log.debug("Caché sin dato -> Neo4j: vecinos de la ciudad {} en la partida {}", ciudadId, partidaId);
        return new VecinosDto(partidaId, ciudadId, ciudadNeo4j.vecinos(partidaId, ciudadId));
    }

    /**
     * Árbol de mutaciones de un agente: estructura y requisitos desde Neo4j, efecto (texto) desde PostgreSQL.
     * No cambia durante el juego, por eso solo expira por TTL. Lo comparten todas las partidas del mismo agente.
     */
    @Cacheable(cacheNames = CacheConfig.ARBOL, key = "#tipoAgente")
    public ArbolDto arbol(String tipoAgente) {
        log.info("Caché sin dato -> Neo4j + PostgreSQL: árbol de mutaciones de '{}'", tipoAgente);
        List<NodoMutacionDto> nodos = mutacionNeo4j.arbol(tipoAgente);

        Map<Integer, String> efectos = mutacionRepo
                .findByIdIn(nodos.stream().map(NodoMutacionDto::mutacionId).toList())
                .stream()
                .collect(Collectors.toMap(Mutacion::getId, Mutacion::getEfecto, (a, b) -> a));

        List<NodoMutacionDto> conEfecto = nodos.stream()
                .map(n -> new NodoMutacionDto(n.mutacionId(), n.mutacionNombre(), n.clase(), n.costo(),
                        efectos.get(n.mutacionId()), n.requiereId()))
                .toList();
        return new ArbolDto(tipoAgente, conEfecto);
    }
}
