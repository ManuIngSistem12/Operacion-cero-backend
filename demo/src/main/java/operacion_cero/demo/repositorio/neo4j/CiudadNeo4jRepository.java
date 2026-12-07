package operacion_cero.demo.repositorio.neo4j;

import operacion_cero.demo.dto.VecinoDto;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * Consultas del MAPA en Neo4j: ciudades, rutas y su estado en cada partida.
 *
 * El mapa (:Ciudad)-[:AUTOROUTE|TGV|VUELO|MARITIMO]->(:Ciudad) es el mismo para todas las partidas,
 * así que el cierre de rutas NO se guarda en la ruta, sino con una relación de la enfermedad de la partida:
 *
 *     (:Enfermedad {partidaId})-[:PROVOCO_CUARENTENA {dia}]->(:Ciudad)
 *
 * Una ruta está "cerrada" en una partida si cualquiera de sus dos ciudades está en cuarentena en esa partida
 * (es la misma regla de RespuestaDelPais: una ciudad en cuarentena cierra todas sus rutas).
 */
@Repository
public class CiudadNeo4jRepository {

    private final Neo4jClient neo4j;

    public CiudadNeo4jRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    /** Vecinos de una ciudad por cada tipo de ruta, con el estado de la ruta en esa partida. */
    public List<VecinoDto> vecinos(long partidaId, int ciudadId) {
        String cypher = """
                MATCH (c:Ciudad {id: $ciudadId})-[r:AUTOROUTE|TGV|VUELO|MARITIMO]->(v:Ciudad)
                OPTIONAL MATCH (e:Enfermedad {partidaId: $partidaId})
                RETURN v.id AS ciudadId, v.nombre AS ciudadNombre, type(r) AS tipoRuta,
                       CASE WHEN e IS NOT NULL
                                 AND (EXISTS { (e)-[:PROVOCO_CUARENTENA]->(c) }
                                      OR EXISTS { (e)-[:PROVOCO_CUARENTENA]->(v) })
                            THEN 'cerrada' ELSE 'abierta' END AS estado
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
                        fila.get("estado").asString()))
                .all());
    }

    /** El país pone una ciudad en cuarentena: desde ese día todas sus rutas quedan cerradas en esta partida. */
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
