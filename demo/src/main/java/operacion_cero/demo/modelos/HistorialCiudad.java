package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Una fila por partida, ciudad y día. estado_ciudades se sobrescribe cada turno;
 * esta tabla conserva la foto de cada día (sanos, infectados, muertos).
 */
@Entity
@Table(name = "historial_ciudades")
@IdClass(HistorialCiudadId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HistorialCiudad {

    @Id
    @Column(name = "hc_partida_id")
    private Long partidaId;

    @Id
    @Column(name = "hc_ciudad_id")
    private Integer ciudadId;

    @Id
    @Column(name = "hc_dia")
    private Integer dia;

    @Column(name = "hc_sanos", nullable = false)
    private Integer sanos;

    @Column(name = "hc_infectados", nullable = false)
    private Integer infectados;

    @Column(name = "hc_muertos", nullable = false)
    private Integer muertos;

    @Column(name = "hc_recuperados", nullable = false)
    private Integer recuperados;

    @Column(name = "hc_nivel_contagio", nullable = false)
    private Integer nivelContagio;

    @Column(name = "hc_cerrada", nullable = false)
    private Boolean cerrada;
}
