package operacion_cero.demo.dto;

import operacion_cero.demo.modelos.HistorialCiudad;

/** Un día del historial de una ciudad. */
public record HistorialCiudadDto(Integer dia, Integer sanos, Integer infectados, Integer muertos,
                                 Integer recuperados, Integer nivelContagio, Boolean cerrada) {

    public static HistorialCiudadDto desde(HistorialCiudad h) {
        return new HistorialCiudadDto(h.getDia(), h.getSanos(), h.getInfectados(), h.getMuertos(),
                h.getRecuperados(), h.getNivelContagio(), h.getCerrada());
    }
}
