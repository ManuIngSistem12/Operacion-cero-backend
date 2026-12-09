package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.Agente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgenteRepository extends JpaRepository<Agente, Integer> {

    Optional<Agente> findByTipo(String tipo);

    List<Agente> findAllByOrderByIdAsc();
}
