package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.HistorialDia;
import operacion_cero.demo.modelos.HistorialDiaId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HistorialDiaRepository extends JpaRepository<HistorialDia, HistorialDiaId> {

    List<HistorialDia> findByPartidaIdOrderByDiaAsc(Long partidaId);

    /** El último día registrado (de aquí se recuperan los puntos parciales). */
    Optional<HistorialDia> findFirstByPartidaIdOrderByDiaDesc(Long partidaId);
}
