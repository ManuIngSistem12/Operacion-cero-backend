package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.HistorialCiudad;
import operacion_cero.demo.modelos.HistorialCiudadId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialCiudadRepository extends JpaRepository<HistorialCiudad, HistorialCiudadId> {

    List<HistorialCiudad> findByPartidaIdAndCiudadIdOrderByDiaAsc(Long partidaId, Integer ciudadId);
}
