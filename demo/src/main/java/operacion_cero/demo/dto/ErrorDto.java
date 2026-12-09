package operacion_cero.demo.dto;

/** Formato único de error de la API: {"status": 409, "error": "Conflict", "mensaje": "Puntos insuficientes"}. */
public record ErrorDto(int status, String error, String mensaje) {
}
