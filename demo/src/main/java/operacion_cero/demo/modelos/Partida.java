package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "partidas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Partida {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pt_id")
    private Long id;

    @Column(name = "pt_nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "pt_estado", nullable = false, length = 20)
    private String estado;              // "activa", "pausada", "finalizada"

    @Column(name = "pt_dia", nullable = false)
    private Integer dia;

    @Column(name = "pt_puntos", nullable = false)
    private Integer puntos;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pt_jugador_id", nullable = false)
    private Jugador jugador;

    @Column(name = "pt_creada_en", nullable = false)
    private LocalDateTime creadaEn;

    @Column(name = "pt_finalizada_en")
    private LocalDateTime finalizadaEn;

    @Column(name = "pt_progreso_cura", nullable = false)
    private Double progresoCura;        // 0.0 a 100.0

    @Column(name = "pt_nivel_alerta", nullable = false)
    private Integer nivelAlerta;        // 0 (normal) - 3 (emergencia)
}