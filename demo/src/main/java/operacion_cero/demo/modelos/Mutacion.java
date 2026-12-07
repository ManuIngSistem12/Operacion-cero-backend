package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "mutaciones",
        uniqueConstraints = @UniqueConstraint(columnNames = {"mt_agente_id", "mt_nombre"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Mutacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "mt_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mt_agente_id", nullable = false)
    private Agente agente;

    @Column(name = "mt_nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "mt_clase", nullable = false, length = 20)
    private String clase;                // "infeccion", "resistencia", "letalidad"

    @Column(name = "mt_costo", nullable = false)
    private Integer costo;

    @Column(name = "mt_efecto", nullable = false, columnDefinition = "TEXT")
    private String efecto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mt_requiere_id")
    private Mutacion requiere;           // otra mutación que es prerrequisito, puede ser null
}