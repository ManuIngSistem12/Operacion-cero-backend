package operacion_cero.demo.dto;

/** Catálogo de ciudades (GET /api/ciudades), para elegir el paciente cero antes de crear la partida. */
public record CiudadDto(
        Integer ciudadId,
        String ciudadNombre,
        Double latitud,
        Double longitud,
        Integer poblacion,
        String clima,
        Integer humedad,
        Integer altitud,
        Integer densidad,
        Integer higiene,
        Integer aguaPotable,
        Integer salud,
        String region) {
}
