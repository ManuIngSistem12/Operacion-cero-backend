package operacion_cero.demo.repositorio.postgres;

import operacion_cero.demo.modelos.Mutacion;
import operacion_cero.demo.modelos.MutacionAdquirida;
import operacion_cero.demo.modelos.MutacionAdquiridaId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface MutacionAdquiridaRepository extends JpaRepository<MutacionAdquirida, MutacionAdquiridaId> {

    /** Las mutaciones que ya compró una enfermedad (el motor las necesita en EstadoJuego). */
    @Query("select ma.mutacion from MutacionAdquirida ma where ma.enfermedad.id = :enfermedadId")
    List<Mutacion> findMutacionesDeEnfermedad(@Param("enfermedadId") UUID enfermedadId);
}
