package operacion_cero.demo.dto;

/**
 * Una mutación en el panel del jugador.
 *  - adquirida:  ya la compró (relación ADQUIRIO en Neo4j)
 *  - disponible: no la tiene y sus requisitos sí (consulta al grafo)
 *  - comprable:  disponible y con puntos suficientes
 */
public record MutacionDto(
        Integer mutacionId,
        String mutacionNombre,
        String clase,
        Integer costo,
        String efecto,
        Integer requiereId,
        Boolean adquirida,
        Integer diaAdquirida,
        Boolean disponible,
        Boolean comprable) {

    /** Copia con "comprable" calculado según los puntos actuales. */
    public MutacionDto conPuntos(int puntos) {
        boolean puede = Boolean.TRUE.equals(disponible) && costo <= puntos;
        return new MutacionDto(mutacionId, mutacionNombre, clase, costo, efecto, requiereId,
                adquirida, diaAdquirida, disponible, puede);
    }
}
