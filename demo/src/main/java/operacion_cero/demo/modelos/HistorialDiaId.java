package operacion_cero.demo.modelos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Clave compuesta de HistorialDia: (partida, día). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HistorialDiaId implements Serializable {
    private Long partidaId;
    private Integer dia;
}
