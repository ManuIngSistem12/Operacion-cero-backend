package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "agentes")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Agente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ag_id")
    private Integer id;

    @Column(name = "ag_tipo", unique = true, nullable = false, length = 20)
    private String tipo;                 // "virus", "bacteria", "hongo", "parasito"

    @Column(name = "ag_velocidad_mutacion", nullable = false)
    private Integer velocidadMutacion;   // 0-100

    @Column(name = "ag_infectividad_base", nullable = false)
    private Integer infectividadBase;    // 0-100

    @Column(name = "ag_letalidad_base", nullable = false)
    private Integer letalidadBase;       // 0-100

    @Column(name = "ag_resistencia_base", nullable = false)
    private Integer resistenciaBase;     // 0-100

    @Column(name = "ag_clima_favorable", columnDefinition = "TEXT")
    private String climaFavorable;

    @Column(name = "ag_tratamiento", columnDefinition = "TEXT")
    private String tratamiento;
}