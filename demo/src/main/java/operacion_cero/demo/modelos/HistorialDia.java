package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Una fila por partida y por día: cómo estaba el país al terminar ese día.
 * Cumple el "historial por día" que pide el enunciado (puntos ganados y avance de la cura).
 */
@Entity
@Table(name = "historial_dias")
@IdClass(HistorialDiaId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HistorialDia {

    @Id
    @Column(name = "hd_partida_id")
    private Long partidaId;

    @Id
    @Column(name = "hd_dia")
    private Integer dia;

    @Column(name = "hd_sanos", nullable = false)
    private Long sanos;

    @Column(name = "hd_infectados", nullable = false)
    private Long infectados;

    @Column(name = "hd_muertos", nullable = false)
    private Long muertos;

    @Column(name = "hd_recuperados", nullable = false)
    private Long recuperados;

    @Column(name = "hd_puntos_ganados", nullable = false)
    private Integer puntosGanados;

    @Column(name = "hd_puntos_totales", nullable = false)
    private Integer puntosTotales;

    @Column(name = "hd_progreso_cura", nullable = false)
    private Double progresoCura;

    @Column(name = "hd_nivel_alerta", nullable = false)
    private Integer nivelAlerta;

    /** Fracciones de punto que el motor acumula de un día a otro (EstadoJuego.puntosParciales). */
    @Column(name = "hd_puntos_parciales", nullable = false)
    private Double puntosParciales;

    @Column(name = "hd_registrado_en", nullable = false)
    private LocalDateTime registradoEn;
}
