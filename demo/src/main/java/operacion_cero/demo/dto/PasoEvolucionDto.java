package operacion_cero.demo.dto;

/** Una mutación adquirida, en el orden en que se compró (relación ADQUIRIO de Neo4j). */
public record PasoEvolucionDto(Integer orden, Integer dia, Integer mutacionId, String mutacionNombre,
                               String clase, Integer costo, Integer requiereId) {
}
