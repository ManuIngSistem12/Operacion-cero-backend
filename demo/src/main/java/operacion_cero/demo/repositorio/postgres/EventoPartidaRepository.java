package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.EventoPartida;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventoPartidaRepository extends JpaRepository<EventoPartida, Long> {

    /** Las últimas 50 noticias, de la más reciente a la más antigua. */
    List<EventoPartida> findTop50ByPartidaIdOrderByDiaDescIdDesc(Long partidaId);

    /** Último evento de fin de partida ("victoria" o "derrota"). */
    Optional<EventoPartida> findFirstByPartidaIdAndTipoInOrderByIdDesc(Long partidaId, Collection<String> tipos);

    /**
     * Evento de fin ("victoria" o "derrota") de TODAS las partidas terminadas, en una sola consulta
     * (para el menú de historial). Ordenado por id: si hubiera dos, el último manda.
     */
    @Query("""
            select e.partida.id as partidaId, e.tipo as tipo
            from EventoPartida e
            where e.tipo in :tipos
            order by e.id
            """)
    List<FinDePartida> findFinales(@Param("tipos") Collection<String> tipos);

    /** Fila de la consulta anterior: Spring Data la llena con los alias de la consulta. */
    interface FinDePartida {
        Long getPartidaId();
        String getTipo();
    }
}
