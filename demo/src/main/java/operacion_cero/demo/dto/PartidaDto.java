package operacion_cero.demo.dto;

import java.time.LocalDateTime;

/**
 * Estado completo de una partida (GET /api/partidas/{id}). Se guarda en la caché "partida".
 * sanos + infectados + muertos + recuperados = poblacionTotal.
 */
public record PartidaDto(
        Long partidaId,
        String nombre,
        String jugadorNombre,
        String tipo,
        String estado,
        String resultado,
        Integer dia,
        Integer puntos,
        Double progresoCura,
        Integer nivelAlerta,
        Long poblacionTotal,
        Long sanos,
        Long infectados,
        Long muertos,
        Long recuperados,
        Integer ciudadesInfectadas,
        Integer ciudadesCerradas,
        LocalDateTime creadaEn,
        LocalDateTime finalizadaEn) {
}
