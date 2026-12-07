package operacion_cero.demo.dto;

import java.time.LocalDateTime;

/** Una fila del menú de historial de partidas (GET /api/partidas). */
public record PartidaResumenDto(
        Long partidaId,
        String nombre,
        String jugadorNombre,
        String tipo,
        String estado,
        Integer dia,
        Integer puntos,
        Double progresoCura,
        LocalDateTime creadaEn,
        LocalDateTime finalizadaEn) {
}
