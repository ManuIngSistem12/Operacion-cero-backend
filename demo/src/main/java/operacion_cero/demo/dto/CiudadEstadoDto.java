package operacion_cero.demo.dto;

import operacion_cero.demo.modelos.Ciudad;
import operacion_cero.demo.modelos.EstadoCiudad;

/** Una ciudad en el mapa de una partida: datos fijos + cómo va la enfermedad en ella. */
public record CiudadEstadoDto(
        Integer ciudadId,
        String ciudadNombre,
        Double latitud,
        Double longitud,
        Integer poblacion,
        Integer humedad,
        Integer densidad,
        String clima,
        Integer altitud,
        Integer sanos,
        Integer infectados,
        Integer muertos,
        Integer recuperados,
        Integer nivelContagio,
        Boolean cerrada) {

    /** Necesita la Ciudad cargada (consulta con JOIN FETCH). */
    public static CiudadEstadoDto desde(EstadoCiudad ec) {
        Ciudad c = ec.getCiudad();
        return new CiudadEstadoDto(c.getId(), c.getNombre(), c.getLatitud(), c.getLongitud(), c.getPoblacion(),
                c.getHumedad(), c.getDensidad(), c.getClima(), c.getAltitud(), sanos(ec), ec.getInfectados(),
                ec.getMuertos(), ec.getRecuperados(), ec.getNivelContagio(), ec.getCerrada());
    }

    /** Sanos = los que todavía se pueden contagiar (la misma cuenta que hace MotorPropagacion). */
    public static int sanos(EstadoCiudad ec) {
        int resto = ec.getCiudad().getPoblacion() - ec.getInfectados() - ec.getMuertos() - ec.getRecuperados();
        return Math.max(0, resto);
    }
}
