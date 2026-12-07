package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "jugadores")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Jugador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "jg_id")
    private Long id;

    @Column(name = "jg_nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "jg_creado_en", nullable = false)
    private LocalDateTime creadoEn;
}