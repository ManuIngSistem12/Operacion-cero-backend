package operacion_cero.demo.dto;

import operacion_cero.demo.modelos.HistorialDia;

/** Un día del historial de la partida (para gráficas). */
public record HistorialDiaDto(Integer dia, Long sanos, Long infectados, Long muertos, Long recuperados,
                              Integer puntosGanados, Integer puntos, Double progresoCura, Integer nivelAlerta) {

    public static HistorialDiaDto desde(HistorialDia h) {
        return new HistorialDiaDto(h.getDia(), h.getSanos(), h.getInfectados(), h.getMuertos(),
                h.getRecuperados(), h.getPuntosGanados(), h.getPuntosTotales(), h.getProgresoCura(),
                h.getNivelAlerta());
    }
}
