package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.Enfermedad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EnfermedadRepository extends JpaRepository<Enfermedad, UUID> {

    /** La enfermedad de una partida junto con su agente (JOIN FETCH evita una segunda consulta LAZY). */
    @Query("select e from Enfermedad e join fetch e.agente where e.partida.id = :partidaId")
    Optional<Enfermedad> findByPartidaConAgente(@Param("partidaId") Long partidaId);

    /** Lista de partidas para el menú de historial: enfermedad + agente + partida + jugador en una sola consulta. */
    @Query("""
            select e from Enfermedad e
              join fetch e.agente
              join fetch e.partida p
              join fetch p.jugador
            order by p.creadaEn desc
            """)
    List<Enfermedad> findTodasConPartida();
}
