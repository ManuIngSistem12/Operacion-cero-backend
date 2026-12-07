package operacion_cero.demo.dto;

/** Una ruta del mapa (sin repetir A→B y B→A) con su estado en la partida. */
public record RutaDto(Integer origenId, Integer destinoId, String tipoRuta, String estado) {
}
