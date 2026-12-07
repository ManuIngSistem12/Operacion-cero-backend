package operacion_cero.demo.dto;

/**
 * Una ruta del mapa (sin repetir A→B y B→A) con su estado en la partida.
 *
 * @param estado "abierta", "restringida" o "casi_cerrada"
 * @param flujo  % de viajeros que sigue pasando: 100, 30 o 10
 */
public record RutaDto(Integer origenId, Integer destinoId, String tipoRuta, String estado, Integer flujo) {
}
