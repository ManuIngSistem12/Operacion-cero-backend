package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.EventoPartida;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventoPartidaRepository extends JpaRepository<EventoPartida, Long> {

    /** Las últimas 50 noticias, de la más reciente a la más antigua. */
    List<EventoPartida> findTop50ByPartidaIdOrderByDiaDescIdDesc(Long partidaId);

    /** Último evento de fin de partida ("victoria" o "derrota"). */
    Optional<EventoPartida> findFirstByPartidaIdAndTipoInOrderByIdDesc(Long partidaId, Collection<String> tipos);
}
