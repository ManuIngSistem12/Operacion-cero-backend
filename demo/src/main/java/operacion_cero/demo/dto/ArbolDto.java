package operacion_cero.demo.dto;

import java.util.List;

/** Árbol completo de mutaciones de un agente. Se guarda en la caché "arbol" (no cambia durante el juego). */
public record ArbolDto(String tipo, List<NodoMutacionDto> mutaciones) {
}
