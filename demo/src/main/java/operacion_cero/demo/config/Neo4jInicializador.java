package operacion_cero.demo.config;

import operacion_cero.demo.repositorio.neo4j.CiudadNeo4jRepository;
import operacion_cero.demo.repositorio.neo4j.MutacionNeo4jRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Al arrancar, crea en Neo4j (si no existen):
 *  - la restricción de unicidad de (:Enfermedad {partidaId});
 *  - el índice de [:CONTAGIO_A {partidaId}] para la cadena de contagio.
 */
@Component
public class Neo4jInicializador implements ApplicationRunner {

    private final MutacionNeo4jRepository mutacionNeo4j;
    private final CiudadNeo4jRepository ciudadNeo4j;

    public Neo4jInicializador(MutacionNeo4jRepository mutacionNeo4j, CiudadNeo4jRepository ciudadNeo4j) {
        this.mutacionNeo4j = mutacionNeo4j;
        this.ciudadNeo4j = ciudadNeo4j;
    }

    @Override
    public void run(ApplicationArguments args) {
        mutacionNeo4j.crearRestricciones();
        ciudadNeo4j.crearIndices();
    }
}
