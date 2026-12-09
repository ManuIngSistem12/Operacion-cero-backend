package operacion_cero.demo.dto;

import java.util.List;

/** Vecinos de una ciudad en una partida. Se guarda en la caché "vecinos" con clave partidaId:ciudadId. */
public record VecinosDto(Long partidaId, Integer ciudadId, List<VecinoDto> vecinos) {
}
