package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.Ciudad;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CiudadRepository extends JpaRepository<Ciudad, Integer> {

    List<Ciudad> findAllByOrderByIdAsc();
}
