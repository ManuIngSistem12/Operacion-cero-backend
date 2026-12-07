package operacion_cero.demo.modelos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Clave compuesta de HistorialCiudad: (partida, ciudad, día). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HistorialCiudadId implements Serializable {
    private Long partidaId;
    private Integer ciudadId;
    private Integer dia;
}
