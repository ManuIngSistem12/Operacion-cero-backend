package operacion_cero.demo.dto;

/**
 * Una ruta que sale de una ciudad.
 *
 * @param tipoRuta AUTOROUTE, TGV, VUELO o MARITIMO
 * @param estado   "abierta", "restringida" o "casi_cerrada" EN ESTA PARTIDA (se guarda en Neo4j)
 * @param flujo    % de viajeros que sigue pasando: 100, 30 o 10
 */
public record VecinoDto(Integer ciudadId, String ciudadNombre, String tipoRuta, String estado, Integer flujo) {
}
