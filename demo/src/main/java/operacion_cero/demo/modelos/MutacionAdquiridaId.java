package operacion_cero.demo.modelos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MutacionAdquiridaId implements Serializable {

    private UUID enfermedadId;
    private Integer mutacionId;
}