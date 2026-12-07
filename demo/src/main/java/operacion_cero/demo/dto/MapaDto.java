package operacion_cero.demo.dto;

import java.util.List;

/** GET /api/partidas/{id}/mapa. Se guarda en la caché "mapa". */
public record MapaDto(Long partidaId, Integer dia, List<CiudadEstadoDto> ciudades) {
}
