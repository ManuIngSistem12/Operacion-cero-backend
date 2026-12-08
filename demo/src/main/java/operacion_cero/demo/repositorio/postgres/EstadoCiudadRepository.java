package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.EstadoCiudad;
import operacion_cero.demo.modelos.EstadoCiudadId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EstadoCiudadRepository extends JpaRepository<EstadoCiudad, EstadoCiudadId> {

    /**
     * Las 20 ciudades de una partida con su Ciudad ya cargada.
     * EstadoCiudad.ciudad es LAZY: sin JOIN FETCH habría 1 consulta extra por ciudad (problema N+1).
     */
    @Query("""
            select ec from EstadoCiudad ec
              join fetch ec.ciudad c
            where ec.partida.id = :partidaId
            order by c.id
            """)
    List<EstadoCiudad> findByPartidaConCiudad(@Param("partidaId") Long partidaId);

    /**
     * Muertos de cada partida (suma de sus 20 ciudades) para el menú de historial.
     * Una sola consulta con GROUP BY para todas las partidas, en vez de una consulta por partida.
     */
    @Query("""
            select ec.partida.id as partidaId, sum(ec.muertos) as muertos
            from EstadoCiudad ec
            group by ec.partida.id
            """)
    List<MuertosPorPartida> muertosPorPartida();

    /** Fila del GROUP BY anterior: Spring Data la llena con los alias de la consulta. */
    interface MuertosPorPartida {
        Long getPartidaId();
        Long getMuertos();
    }
}
