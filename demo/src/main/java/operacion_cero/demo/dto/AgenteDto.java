package operacion_cero.demo.dto;

/** Los 4 tipos de enfermedad (GET /api/agentes), para la pantalla de selección. */
public record AgenteDto(
        Integer agenteId,
        String tipo,
        Integer velocidadMutacion,
        Integer infectividadBase,
        Integer letalidadBase,
        Integer resistenciaBase,
        String climaFavorable,
        String tratamiento) {
}
