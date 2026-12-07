package operacion_cero.demo.dto;

import java.util.List;

/** GET /api/partidas/{id}/eventos. Se guarda en la caché "eventos". */
public record EventosDto(Long partidaId, List<EventoDto> eventos) {
}
