package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "mutaciones_adquiridas")
@IdClass(MutacionAdquiridaId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MutacionAdquirida {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_enfermedad_id", nullable = false)
    private Enfermedad enfermedad;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ma_mutacion_id", nullable = false)
    private Mutacion mutacion;

    @Column(name = "ma_dia", nullable = false)
    private Integer dia;
}