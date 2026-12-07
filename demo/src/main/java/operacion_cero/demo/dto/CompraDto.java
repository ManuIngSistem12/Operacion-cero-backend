package operacion_cero.demo.dto;

/** Respuesta de POST /api/partidas/{id}/mutaciones/{mutacionId}. */
public record CompraDto(Long partidaId, Integer mutacionId, String mutacionNombre, Integer costo,
                        Integer puntos, Integer dia) {
}
