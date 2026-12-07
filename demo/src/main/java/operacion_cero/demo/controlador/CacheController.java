package operacion_cero.demo.controlador;

import operacion_cero.demo.dto.CacheEstadisticaDto;
import operacion_cero.demo.repositorio.redis.CacheService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Para la demostración de Redis: cuántas lecturas salieron de la caché (aciertos) y cuántas no (fallos). */
@RestController
@RequestMapping("/api/cache")
public class CacheController {

    private final CacheService cache;

    public CacheController(CacheService cache) {
        this.cache = cache;
    }

    @GetMapping("/estadisticas")
    public List<CacheEstadisticaDto> estadisticas() {
        return cache.estadisticas();
    }

    /** Pone los contadores en 0 (útil justo antes de la demostración). */
    @DeleteMapping("/estadisticas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reiniciar() {
        cache.reiniciarEstadisticas();
    }
}
