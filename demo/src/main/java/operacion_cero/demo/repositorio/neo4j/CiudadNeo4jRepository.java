package operacion_cero.demo.repositorio.neo4j;

import operacion_cero.demo.dto.ContagioDto;
import operacion_cero.demo.dto.VecinoDto;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * Consultas del MAPA en Neo4j: ciudades, rutas y su estado en cada partida.
 *
 * El mapa (:Ciudad)-[:AUTOROUTE|TGV|VUELO|MARITIMO]->(:Ciudad) es el mismo para todas las partidas,
 * así que el estado de cada ruta NO se guarda en la ruta, sino con relaciones de la enfermedad de la partida:
 *
 *     (:Enfermedad {partidaId})-[:RESTRINGE {origenId, destinoId, tipo, estado, flujo, dia}]->(:Ciudad {id: origenId})
 *         estado: "restringida" (flujo 30) o "casi_cerrada" (flujo 10). Sin relación = "abierta" (flujo 100).
 *         origenId es siempre el menor de los dos ids, así A-B y B-A comparten la misma relación.
 *
 *     (:Enfermedad {partidaId})-[:PROVOCO_CUARENTENA {dia}]->(:Ciudad)   cuarentena interna de la ciudad
 *
 *     (:Ciudad)-[:CONTAGIO_A {partidaId, dia, ruta}]->(:Ciudad)          cadena de contagio de la partida
 */
@Repository
public class CiudadNeo4jRepository {

    private final Neo4jClient neo4j;

    public CiudadNeo4jRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    /** Vecinos de una ciudad por cada tipo de ruta, con el estado y el flujo de la ruta en esa partida. */
    public List<VecinoDto> vecinos(long partidaId, int ciudadId) {
        String cypher = """
                MATCH (c:Ciudad {id: $ciudadId})-[r:AUTOROUTE|TGV|VUELO|MARITIMO]->(v:Ciudad)
                OPTIONAL MATCH (:Enfermedad {partidaId: $partidaId})-[x:RESTRINGE]->(:Ciudad)
                  WHERE x.tipo = type(r)
                    AND x.origenId = CASE WHEN c.id < v.id THEN c.id ELSE v.id END
                    AND x.destinoId = CASE WHEN c.id < v.id THEN v.id ELSE c.id END
                RETURN v.id AS ciudadId, v.nombre AS ciudadNombre, type(r) AS tipoRuta,
                       coalesce(x.estado, 'abierta') AS estado, coalesce(x.flujo, 100) AS flujo
                ORDER BY ciudadId, tipoRuta
                """;
        return new ArrayList<>(neo4j.query(cypher)
                .bind(partidaId).to("partidaId")
                .bind(ciudadId).to("ciudadId")
                .fetchAs(VecinoDto.class)
                .mappedBy((tipos, fila) -> new VecinoDto(
                        fila.get("ciudadId").asInt(),
                        fila.get("ciudadNombre").asString(),
                        fila.get("tipoRuta").asString(),
                        fila.get("estado").asString(),
                        fila.get("flujo").asInt()))
                .all());
    }

    /** Guarda el estado de una ruta en esta partida (el motor la restringió, la casi cerró o la reabrió). */
    public void guardarRuta(long partidaId, int origenId, int destinoId, String tipo, String estado,
                            int flujo, int dia) {
        neo4j.query("""
                        MATCH (e:Enfermedad {partidaId: $partidaId}), (o:Ciudad {id: $origenId})
                        MERGE (e)-[x:RESTRINGE {origenId: $origenId, destinoId: $destinoId, tipo: $tipo}]->(o)
                        SET x.estado = $estado, x.flujo = $flujo, x.dia = $dia
                        """)
                .bind(partidaId).to("partidaId")
                .bind(Math.min(origenId, destinoId)).to("origenId")
                .bind(Math.max(origenId, destinoId)).to("destinoId")
                .bind(tipo).to("tipo")
                .bind(estado).to("estado")
                .bind(flujo).to("flujo")
                .bind(dia).to("dia")
                .run();
    }

    /** La enfermedad saltó de una ciudad a otra por una ruta (cadena de contagio). */
    public void registrarContagio(long partidaId, int origenId, int destinoId, String tipoRuta, int dia) {
        neo4j.query("""
                        MATCH (o:Ciudad {id: $origenId}), (d:Ciudad {id: $destinoId})
                        CREATE (o)-[:CONTAGIO_A {partidaId: $partidaId, dia: $dia, ruta: $ruta}]->(d)
                        """)
                .bind(partidaId).to("partidaId")
                .bind(origenId).to("origenId")
                .bind(destinoId).to("destinoId")
                .bind(tipoRuta).to("ruta")
                .bind(dia).to("dia")
                .run();
    }

    /**
     * Índice sobre la propiedad partidaId de CONTAGIO_A, porque estas relaciones se acumulan partida tras
     * partida. Neo4j decide por costo si lo usa: con pocas partidas prefiere recorrer las 20 ciudades
     * (se ve con EXPLAIN); cuando hay muchas, el índice evita revisar los contagios de todas.
     */
    public void crearIndices() {
        neo4j.query("""
                CREATE INDEX contagio_partida IF NOT EXISTS
                FOR ()-[c:CONTAGIO_A]-() ON (c.partidaId)
                """).run();
    }

    /** Cadena de contagio de una partida, en el orden en que la enfermedad fue saltando. */
    public List<ContagioDto> contagios(long partidaId) {
        String cypher = """
                MATCH (o:Ciudad)-[c:CONTAGIO_A]->(d:Ciudad)
                WHERE c.partidaId = $partidaId
                RETURN c.dia AS dia, o.id AS origenId, o.nombre AS origenNombre,
                       d.id AS destinoId, d.nombre AS destinoNombre, c.ruta AS tipoRuta
                ORDER BY dia, origenId, destinoId
                """;
        return new ArrayList<>(neo4j.query(cypher)
                .bind(partidaId).to("partidaId")
                .fetchAs(ContagioDto.class)
                .mappedBy((tipos, fila) -> new ContagioDto(
                        fila.get("dia").asInt(),
                        fila.get("origenId").asInt(),
                        fila.get("origenNombre").asString(),
                        fila.get("destinoId").asInt(),
                        fila.get("destinoNombre").asString(),
                        fila.get("tipoRuta").asString()))
                .all());
    }

    /** El país pone una ciudad en cuarentena interna (no cierra sus rutas: eso lo hace RESTRINGE). */
    public void registrarCuarentena(long partidaId, int ciudadId, int dia) {
        neo4j.query("""
                        MATCH (e:Enfermedad {partidaId: $partidaId}), (c:Ciudad {id: $ciudadId})
                        MERGE (e)-[q:PROVOCO_CUARENTENA]->(c)
                          ON CREATE SET q.dia = $dia
                        """)
                .bind(partidaId).to("partidaId")
                .bind(ciudadId).to("ciudadId")
                .bind(dia).to("dia")
                .run();
    }
}
