package operacion_cero.demo.dto;

/**
 * Un salto de la enfermedad de una ciudad a otra (cadena de contagio guardada en Neo4j).
 *
 * @param tipoRuta ruta por la que viajó: AUTOROUTE, TGV, VUELO o MARITIMO
 */
public record ContagioDto(Integer dia, Integer origenId, String origenNombre, Integer destinoId,
                          String destinoNombre, String tipoRuta) {
}
