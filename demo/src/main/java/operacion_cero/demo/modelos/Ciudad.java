package operacion_cero.demo.modelos;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "ciudades")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ciudad {

    @Id
    @Column(name = "cd_id")
    private Integer id;

    @Column(name = "cd_nombre", unique = true, nullable = false)
    private String nombre;

    @Column(name = "cd_latitud", nullable = false)
    private Double latitud;

    @Column(name = "cd_longitud", nullable = false)
    private Double longitud;

    @Column(name = "cd_poblacion", nullable = false)
    private Integer poblacion;

    @Column(name = "cd_clima", nullable = false)
    private String clima;

    @Column(name = "cd_humedad", nullable = false)
    private Integer humedad;

    @Column(name = "cd_altitud", nullable = false)
    private Integer altitud;

    @Column(name = "cd_densidad")
    private Integer densidad;

    @Column(name = "cd_higiene", nullable = false)
    private Integer higiene;

    @Column(name = "cd_agua_potable", nullable = false)
    private Integer aguaPotable;

    @Column(name = "cd_salud", nullable = false)
    private Integer salud;

    @Column(name = "cd_region", nullable = false)
    private String region;
}