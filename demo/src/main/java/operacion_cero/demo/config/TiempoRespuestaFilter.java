package operacion_cero.demo.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Escribe en consola cuánto tardó cada petición a la API, por ejemplo:
 *   GET /api/partidas/7/mapa -> 200 en 38 ms   (fallo de caché: fue a PostgreSQL)
 *   GET /api/partidas/7/mapa -> 200 en 3 ms    (acierto: salió de Redis)
 * Sirve para demostrar el efecto de la caché en los tiempos de respuesta.
 */
@Component
public class TiempoRespuestaFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(TiempoRespuestaFilter.class);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long inicio = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            log.info("{} {} -> {} en {} ms", request.getMethod(), request.getRequestURI(), response.getStatus(), ms);
        }
    }
}
