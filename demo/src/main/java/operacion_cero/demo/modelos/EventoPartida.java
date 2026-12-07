package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "eventos_partida")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventoPartida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ep_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ep_partida_id", nullable = false)
    private Partida partida;

    @Column(name = "ep_dia", nullable = false)
    private Integer dia;

    @Column(name = "ep_tipo", nullable = false, length = 40)
    private String tipo;                // "cierre_ruta", "alerta_sube", "cura_avanza", etc.

    @Column(name = "ep_descripcion", nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "ep_creado_en", nullable = false)
    private LocalDateTime creadoEn;
}