package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.Partida;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartidaRepository extends JpaRepository<Partida, Long> {
}
