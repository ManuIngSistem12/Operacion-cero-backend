package operacion_cero.demo.dto;

import java.time.LocalDateTime;

/**
 * Una fila del menú de historial de partidas (GET /api/partidas).
 *
 * @param resultado "en_curso", "victoria" o "derrota"
 * @param muertos   muertos de toda Francia al último día jugado (sirve para ordenar un ranking)
 */
public record PartidaResumenDto(
        Long partidaId,
        String nombre,
        String jugadorNombre,
        String tipo,
        String estado,
        String resultado,
        Integer dia,
        Integer puntos,
        Double progresoCura,
        Long muertos,
        LocalDateTime creadaEn,
        LocalDateTime finalizadaEn) {
}
