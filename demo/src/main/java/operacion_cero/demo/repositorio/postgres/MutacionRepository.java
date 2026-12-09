package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.Mutacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MutacionRepository extends JpaRepository<Mutacion, Integer> {

    /** Una mutación con su agente cargado (para comprobar que corresponde al agente de la partida). */
    @Query("select m from Mutacion m join fetch m.agente where m.id = :id")
    Optional<Mutacion> findConAgente(@Param("id") Integer id);

    /** Datos que Neo4j no tiene (el efecto en texto) para un grupo de mutaciones. */
    List<Mutacion> findByIdIn(Collection<Integer> ids);

    /** Catálogo de mutaciones de un agente: el motor elige de aquí las mutaciones espontáneas. */
    List<Mutacion> findByAgenteId(Integer agenteId);
}
