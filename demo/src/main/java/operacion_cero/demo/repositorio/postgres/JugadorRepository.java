package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.Jugador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {

    /** Spring genera la consulta a partir del nombre del método: WHERE lower(jg_nombre) = lower(?). */
    Optional<Jugador> findFirstByNombreIgnoreCase(String nombre);
}
