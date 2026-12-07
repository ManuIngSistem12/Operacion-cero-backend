package operacion_cero.demo.config;

import operacion_cero.demo.repositorio.neo4j.MutacionNeo4jRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Al arrancar, crea en Neo4j la restricción de unicidad de (:Enfermedad {partidaId}) si no existe. */
@Component
public class Neo4jInicializador implements ApplicationRunner {

    private final MutacionNeo4jRepository mutacionNeo4j;

    public Neo4jInicializador(MutacionNeo4jRepository mutacionNeo4j) {
        this.mutacionNeo4j = mutacionNeo4j;
    }

    @Override
    public void run(ApplicationArguments args) {
        mutacionNeo4j.crearRestricciones();
    }
}
