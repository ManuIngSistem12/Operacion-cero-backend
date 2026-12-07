package operacion_cero.demo.dto;

import operacion_cero.demo.logica.GameLoop;

import java.util.List;

/** Respuesta de POST /api/partidas/{id}/dia: qué pasó en el turno. */
public record DiaDto(
        Long partidaId,
        Integer dia,
        Long nuevosInfectados,
        Long nuevasMuertes,
        Long nuevosRecuperados,
        Integer puntosGanados,
        Integer puntos,
        Double progresoCura,
        Integer nivelAlerta,
        List<String> ciudadesNuevas,
        List<EventoDto> eventos,
        String resultado) {

    /** Convierte el ResultadoDia del motor de Manu (que trae entidades) en un DTO seguro para JSON. */
    public static DiaDto desde(Long partidaId, GameLoop.ResultadoDia r) {
        return new DiaDto(partidaId, r.dia(), r.nuevosInfectados(), r.nuevasMuertes(), r.nuevosRecuperados(),
                r.puntosGanados(), r.puntosTotales(), r.progresoCura(), r.nivelAlerta(), r.ciudadesNuevas(),
                r.eventos().stream().map(EventoDto::desde).toList(), r.resultado());
    }
}
