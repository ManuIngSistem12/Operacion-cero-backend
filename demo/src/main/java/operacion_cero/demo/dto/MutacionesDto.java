package operacion_cero.demo.dto;

import java.util.List;

/**
 * GET /api/partidas/{id}/mutaciones.
 * En la caché "mutaciones" se guarda SIN puntos (puntos = null, comprable = false), porque los puntos
 * cambian cada día y eso obligaría a invalidar la caché en cada turno. Los puntos se aplican al responder.
 */
public record MutacionesDto(Long partidaId, String tipo, Integer puntos, List<MutacionDto> mutaciones) {

    public MutacionesDto conPuntos(int puntosActuales) {
        return new MutacionesDto(partidaId, tipo, puntosActuales,
                mutaciones.stream().map(m -> m.conPuntos(puntosActuales)).toList());
    }
}
