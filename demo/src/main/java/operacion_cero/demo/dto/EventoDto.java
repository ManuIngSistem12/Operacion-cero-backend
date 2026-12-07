package operacion_cero.demo.dto;

import operacion_cero.demo.modelos.EventoPartida;

import java.time.LocalDateTime;

/** Una noticia del país. Se usa en vez de EventoPartida porque esa entidad trae la Partida LAZY. */
public record EventoDto(Long eventoId, Integer dia, String tipo, String descripcion, LocalDateTime creadoEn) {

    public static EventoDto desde(EventoPartida e) {
        return new EventoDto(e.getId(), e.getDia(), e.getTipo(), e.getDescripcion(), e.getCreadoEn());
    }
}
