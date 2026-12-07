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
}
