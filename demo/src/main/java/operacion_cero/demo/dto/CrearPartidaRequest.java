package operacion_cero.demo.dto;

/**
 * Cuerpo de POST /api/partidas.
 *
 * @param nombre        nombre que el jugador le pone a la enfermedad (también nombra la partida)
 * @param tipo          "virus", "bacteria", "hongo" o "parasito"
 * @param ciudadId      ciudad del paciente cero
 * @param jugadorNombre opcional; si no existe un jugador con ese nombre, se crea
 */
public record CrearPartidaRequest(String nombre, String tipo, Integer ciudadId, String jugadorNombre) {
}
