package operacion_cero.demo.dto;

/** Aciertos y fallos de una caché de Redis desde que arrancó la aplicación (para la demostración). */
public record CacheEstadisticaDto(String cache, long lecturas, long aciertos, long fallos, long escrituras,
                                  long eliminaciones, double porcentajeAciertos) {
}
