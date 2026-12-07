package operacion_cero.demo.modelos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EstadoCiudadId implements Serializable {

    private Long partidaId;
    private Integer ciudadId;
}