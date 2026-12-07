package operacion_cero.demo.repositorio.neo4j;

import operacion_cero.demo.dto.NodoMutacionDto;
import operacion_cero.demo.dto.PasoEvolucionDto;
import org.neo4j.driver.Value;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Consultas del ÁRBOL DE MUTACIONES y de la EVOLUCIÓN de la enfermedad en Neo4j.
 *
 *   (:Mutacion)-[:APLICA_A]->(:Agente)               qué mutaciones tiene cada agente
 *   (:Mutacion)-[:REQUIERE]->(:Mutacion)             árbol evolutivo (apunta al prerrequisito)
 *   (:Enfermedad)-[:ES_DE_TIPO]->(:Agente)           la enfermedad de cada partida (la crea el backend)
 *   (:Enfermedad)-[:PACIENTE_CERO {dia: 0}]->(:Ciudad)
 *   (:Enfermedad)-[:ADQUIRIO {dia, orden}]->(:Mutacion)   cada compra del jugador
 */
@Repository
public class MutacionNeo4jRepository {

    private final Neo4jClient neo4j;

    public MutacionNeo4jRepository(Neo4jClient neo4j) {
        this.neo4j = neo4j;
    }

    /** Una partida tiene una sola enfermedad en el grafo. Se ejecuta al arrancar (IF NOT EXISTS). */
    public void crearRestricciones() {
        neo4j.query("""
                CREATE CONSTRAINT enfermedad_partida IF NOT EXISTS
                FOR (e:Enfermedad) REQUIRE e.partidaId IS UNIQUE
                """).run();
    }

    /** Todas las mutaciones de un agente con su prerrequisito (el efecto en texto está en PostgreSQL). */
    public List<NodoMutacionDto> arbol(String tipoAgente) {
        String cypher = """
                MATCH (m:Mutacion)-[:APLICA_A]->(:Agente {tipo: $tipo})
                OPTIONAL MATCH (m)-[:REQUIERE]->(req:Mutacion)
                RETURN m.id AS id, m.nombre AS nombre, m.clase AS clase, m.costo AS costo, req.id AS requiereId
                ORDER BY id
                """;
        return new ArrayList<>(neo4j.query(cypher)
                .bind(tipoAgente).to("tipo")
                .fetchAs(NodoMutacionDto.class)
                .mappedBy((tipos, fila) -> new NodoMutacionDto(
                        fila.get("id").asInt(),
                        fila.get("nombre").asString(),
                        fila.get("clase").asString(),
                        fila.get("costo").asInt(),
                        null,
                        enteroONulo(fila.get("requiereId"))))
                .all());
    }

    /** Crea el nodo de la enfermedad de una partida, conectado a su agente y a la ciudad del paciente cero. */
    public void crearEnfermedad(long partidaId, UUID enfermedadId, String nombre, String tipoAgente, int ciudadId) {
        neo4j.query("""
                        MATCH (a:Agente {tipo: $tipo}), (c:Ciudad {id: $ciudadId})
                        CREATE (e:Enfermedad {id: $enfermedadId, partidaId: $partidaId, nombre: $nombre,
                                              creadaEn: datetime()})
                        CREATE (e)-[:ES_DE_TIPO]->(a)
                        CREATE (e)-[:PACIENTE_CERO {dia: 0}]->(c)
                        """)
                .bind(tipoAgente).to("tipo")
                .bind(ciudadId).to("ciudadId")
                .bind(enfermedadId.toString()).to("enfermedadId")
                .bind(partidaId).to("partidaId")
                .bind(nombre).to("nombre")
                .run();
    }

    /** El jugador compró una mutación: se conecta la enfermedad con ella guardando el día y el orden. */
    public void registrarMutacion(long partidaId, int mutacionId, int dia) {
        neo4j.query("""
                        MATCH (e:Enfermedad {partidaId: $partidaId}), (m:Mutacion {id: $mutacionId})
                        OPTIONAL MATCH (e)-[previa:ADQUIRIO]->(:Mutacion)
                        WITH e, m, count(previa) AS compradas
                        MERGE (e)-[x:ADQUIRIO]->(m)
                          ON CREATE SET x.dia = $dia, x.orden = compradas + 1
                        """)
                .bind(partidaId).to("partidaId")
                .bind(mutacionId).to("mutacionId")
                .bind(dia).to("dia")
                .run();
    }

    /**
     * MUTACIONES DISPONIBLES (consulta clave del enunciado): las del agente de la enfermedad que todavía
     * no tiene y cuyos requisitos ya están conectados a la enfermedad con ADQUIRIO.
     */
    public List<Integer> disponibles(long partidaId) {
        String cypher = """
                MATCH (e:Enfermedad {partidaId: $partidaId})-[:ES_DE_TIPO]->(:Agente)<-[:APLICA_A]-(m:Mutacion)
                WHERE NOT EXISTS { (e)-[:ADQUIRIO]->(m) }
                OPTIONAL MATCH (m)-[:REQUIERE]->(req:Mutacion)
                WITH e, m, collect(req) AS requisitos
                WHERE all(r IN requisitos WHERE EXISTS { (e)-[:ADQUIRIO]->(r) })
                RETURN m.id AS id
                ORDER BY id
                """;
        return new ArrayList<>(neo4j.query(cypher)
                .bind(partidaId).to("partidaId")
                .fetchAs(Integer.class)
                .mappedBy((tipos, fila) -> fila.get("id").asInt())
                .all());
    }

    /** EVOLUCIÓN de la enfermedad (consulta clave del enunciado): qué compró, en qué orden y qué día. */
    public List<PasoEvolucionDto> evolucion(long partidaId) {
        String cypher = """
                MATCH (e:Enfermedad {partidaId: $partidaId})-[x:ADQUIRIO]->(m:Mutacion)
                OPTIONAL MATCH (m)-[:REQUIERE]->(req:Mutacion)
                RETURN x.orden AS orden, x.dia AS dia, m.id AS id, m.nombre AS nombre,
                       m.clase AS clase, m.costo AS costo, req.id AS requiereId
                ORDER BY orden
                """;
        return new ArrayList<>(neo4j.query(cypher)
                .bind(partidaId).to("partidaId")
                .fetchAs(PasoEvolucionDto.class)
                .mappedBy((tipos, fila) -> new PasoEvolucionDto(
                        fila.get("orden").asInt(),
                        fila.get("dia").asInt(),
                        fila.get("id").asInt(),
                        fila.get("nombre").asString(),
                        fila.get("clase").asString(),
                        fila.get("costo").asInt(),
                        enteroONulo(fila.get("requiereId"))))
                .all());
    }

    private static Integer enteroONulo(Value valor) {
        return valor.isNull() ? null : valor.asInt();
    }
}
