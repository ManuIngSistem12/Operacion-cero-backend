package operacion_cero.demo.controlador;

import operacion_cero.demo.dto.AgenteDto;
import operacion_cero.demo.dto.CiudadDto;
import operacion_cero.demo.servicio.ConsultaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Datos fijos que el frontend necesita ANTES de crear una partida (pantalla "Nueva partida"). */
@RestController
@RequestMapping("/api")
public class CatalogoController {

    private final ConsultaService consultas;

    public CatalogoController(ConsultaService consultas) {
        this.consultas = consultas;
    }

    /** Las 20 ciudades, para elegir el paciente cero. */
    @GetMapping("/ciudades")
    public List<CiudadDto> ciudades() {
        return consultas.ciudades();
    }

    /** Los 4 tipos de enfermedad con sus atributos base. */
    @GetMapping("/agentes")
    public List<AgenteDto> agentes() {
        return consultas.agentes();
    }
}
