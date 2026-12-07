package operacion_cero.demo.config;

import operacion_cero.demo.dto.*;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;
import java.util.Map;

/**
 * Caché en Redis.
 *
 * Cada caché guarda un tipo de DTO como JSON, con su propio TTL. La clave en Redis queda
 * "nombreCache::clave", por ejemplo "mapa::7" o "vecinos::7:3" (partida 7, ciudad 3).
 *
 * | Caché       | Qué guarda                          | TTL    | Se invalida cuando…                         |
 * |-------------|-------------------------------------|--------|---------------------------------------------|
 * | arbol       | mutaciones de un agente (Neo4j)     | 30 min | nunca: el árbol no cambia durante el juego  |
 * | vecinos     | rutas de una ciudad en una partida  | 10 min | el país pone en cuarentena esa ciudad o un vecino |
 * | mutaciones  | panel de mutaciones de una partida  | 10 min | el jugador compra una mutación              |
 * | partida     | estado completo de una partida      | 60 s   | se avanza un día o se compra una mutación   |
 * | mapa        | las 20 ciudades con sus cifras      | 60 s   | se avanza un día                            |
 * | eventos     | noticias del país                   | 60 s   | se avanza un día                            |
 *
 * El TTL es la red de seguridad; la invalidación explícita es lo que garantiza que nunca se muestre
 * un dato viejo.
 */
@Configuration
// HIGHEST_PRECEDENCE: la caché se revisa ANTES de abrir la transacción. Si hay acierto,
// ni siquiera se pide una conexión a PostgreSQL; y las invalidaciones de @CacheEvict ocurren
// DESPUÉS de confirmar la transacción.
@EnableCaching(order = Ordered.HIGHEST_PRECEDENCE)
public class CacheConfig {

    public static final String ARBOL = "arbol";
    public static final String VECINOS = "vecinos";
    public static final String MUTACIONES = "mutaciones";
    public static final String PARTIDA = "partida";
    public static final String MAPA = "mapa";
    public static final String EVENTOS = "eventos";

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory conexion) {
        Map<String, RedisCacheConfiguration> caches = Map.of(
                ARBOL, configuracion(ArbolDto.class, Duration.ofMinutes(30)),
                VECINOS, configuracion(VecinosDto.class, Duration.ofMinutes(10)),
                MUTACIONES, configuracion(MutacionesDto.class, Duration.ofMinutes(10)),
                PARTIDA, configuracion(PartidaDto.class, Duration.ofSeconds(60)),
                MAPA, configuracion(MapaDto.class, Duration.ofSeconds(60)),
                EVENTOS, configuracion(EventosDto.class, Duration.ofSeconds(60)));

        return RedisCacheManager.builder(conexion)
                .withInitialCacheConfigurations(caches)
                .disableCreateOnMissingCache() // un nombre de caché mal escrito falla en vez de crear otra
                .enableStatistics()            // aciertos/fallos para GET /api/cache/estadisticas
                .transactionAware()            // una invalidación dentro de una transacción espera al commit
                .build();
    }

    /** TTL + serializador JSON tipado (Jackson 3) para los valores; las claves quedan como texto. */
    private static <T> RedisCacheConfiguration configuracion(Class<T> tipo, Duration ttl) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(tipo)));
    }
}
