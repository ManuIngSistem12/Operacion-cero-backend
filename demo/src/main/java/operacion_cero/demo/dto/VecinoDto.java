package operacion_cero.demo.dto;

/**
 * Una ruta que sale de una ciudad.
 *
 * @param tipoRuta AUTOROUTE, TGV, VUELO o MARITIMO
 * @param estado   "abierta" o "cerrada" EN ESTA PARTIDA (se calcula en Neo4j)
 */
public record VecinoDto(Integer ciudadId, String ciudadNombre, String tipoRuta, String estado) {
}
