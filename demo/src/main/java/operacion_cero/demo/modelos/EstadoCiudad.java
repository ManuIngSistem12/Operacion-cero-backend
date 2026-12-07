package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "estado_ciudades")
@IdClass(EstadoCiudadId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EstadoCiudad {

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ec_partida_id", nullable = false)
    private Partida partida;

    @Id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ec_ciudad_id", nullable = false)
    private Ciudad ciudad;

    @Column(name = "ec_infectados", nullable = false)
    private Integer infectados;

    @Column(name = "ec_muertos", nullable = false)
    private Integer muertos;

    @Column(name = "ec_recuperados", nullable = false)
    private Integer recuperados;

    @Column(name = "ec_nivel_contagio", nullable = false)
    private Integer nivelContagio;      // 0-100

    @Column(name = "ec_cerrada", nullable = false)
    private Boolean cerrada;

    @Column(name = "ec_actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;
}