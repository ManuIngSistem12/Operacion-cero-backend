package operacion_cero.demo.dto;

import java.util.List;

/** GET /api/partidas/{id}/evolucion: el camino evolutivo de la enfermedad según el grafo. */
public record EvolucionDto(Long partidaId, String enfermedadNombre, String tipo, List<PasoEvolucionDto> pasos) {
}
