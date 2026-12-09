package operacion_cero.demo.repositorio.redis;

import operacion_cero.demo.dto.CacheEstadisticaDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheDecorator;
import org.springframework.data.redis.cache.CacheStatistics;
import org.springframework.data.redis.cache.RedisCache;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

import static operacion_cero.demo.config.CacheConfig.VECINOS;

/**
 * Operaciones de caché que no se pueden expresar con @Cacheable/@CacheEvict:
 * invalidaciones calculadas en tiempo de ejecución y estadísticas para la demostración.
 */
@Service
public class CacheService {

    private static final Logger log = LoggerFactory.getLogger(CacheService.class);

    private final CacheManager cacheManager;

    public CacheService(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    /** Clave de la caché "vecinos": "partidaId:ciudadId". La usa también el @Cacheable de GrafoService. */
    public static String claveVecinos(Long partidaId, Integer ciudadId) {
        return partidaId + ":" + ciudadId;
    }

    /** Borra una entrada concreta de una caché. */
    public void invalidar(String nombreCache, Object clave) {
        Cache cache = cacheManager.getCache(nombreCache);
        if (cache != null) {
            cache.evict(clave);
            log.info("Caché invalidada: {}::{}", nombreCache, clave);
        }
    }

    /**
     * Una ciudad entró en cuarentena: cambian sus rutas y las de cada vecino (la ruta tiene dos extremos).
     * Solo se borran esas claves; el resto del mapa de la partida sigue en caché.
     */
    public void invalidarVecinos(Long partidaId, int ciudadId, Collection<Integer> vecinos) {
        invalidar(VECINOS, claveVecinos(partidaId, ciudadId));
        for (Integer vecino : vecinos) {
            invalidar(VECINOS, claveVecinos(partidaId, vecino));
        }
    }

    /** Aciertos y fallos de cada caché desde que arrancó la aplicación (o desde el último reinicio). */
    public List<CacheEstadisticaDto> estadisticas() {
        List<CacheEstadisticaDto> lista = new ArrayList<>();
        for (String nombre : new TreeSet<>(cacheManager.getCacheNames())) {
            RedisCache cache = redisCache(nombre);
            if (cache == null) continue;
            CacheStatistics s = cache.getStatistics();
            long lecturas = s.getHits() + s.getMisses();
            double porcentaje = lecturas == 0 ? 0 : Math.round(s.getHits() * 1000.0 / lecturas) / 10.0;
            lista.add(new CacheEstadisticaDto(nombre, lecturas, s.getHits(), s.getMisses(), s.getPuts(),
                    s.getDeletes(), porcentaje));
        }
        return lista;
    }

    public void reiniciarEstadisticas() {
        for (String nombre : cacheManager.getCacheNames()) {
            RedisCache cache = redisCache(nombre);
            if (cache != null) cache.clearStatistics();
        }
    }

    /** Con transactionAware() el CacheManager envuelve cada RedisCache; aquí se desenvuelve. */
    private RedisCache redisCache(String nombre) {
        Cache cache = cacheManager.getCache(nombre);
        if (cache instanceof TransactionAwareCacheDecorator decorador) {
            cache = decorador.getTargetCache();
        }
        return cache instanceof RedisCache redis ? redis : null;
    }
}
