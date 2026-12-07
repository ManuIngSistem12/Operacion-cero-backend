package operacion_cero.demo.dto;

/** Una mutación del árbol de un agente (datos fijos, sin estado de partida). */
public record NodoMutacionDto(
        Integer mutacionId,
        String mutacionNombre,
        String clase,
        Integer costo,
        String efecto,
        Integer requiereId) {
}
