package com.eduardo.ecommerce.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;

/**
 * ✅ MEDIO-007 FIX: Filtro para logging automático de requests HTTP
 * Registra: método, URI, status code, tiempo de respuesta
 *
 * Este filtro intercepta todas las peticiones HTTP y registra:
 * - Método HTTP (GET, POST, PUT, DELETE, etc.)
 * - URI completo con query parameters
 * - Status code de la respuesta
 * - Tiempo de ejecución en milisegundos
 *
 * El nivel de logging depende del status code:
 * - INFO: 200-399 (éxito)
 * - WARN: 400-499 (errores de cliente)
 * - ERROR: 500-599 (errores de servidor)
 */
@Slf4j
@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Envolver request y response para poder leer el contenido sin consumirlo
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        String method = request.getMethod();
        String uri = request.getRequestURI();
        String queryString = request.getQueryString();
        String fullUrl = queryString != null ? uri + "?" + queryString : uri;

        long startTime = System.currentTimeMillis();

        try {
            // Ejecutar la cadena de filtros
            filterChain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            int status = response.getStatus();

            // Log con nivel apropiado según status code
            if (status >= 500) {
                log.error("HTTP {} {} - Status: {} - Duration: {}ms",
                        method, fullUrl, status, duration);
            } else if (status >= 400) {
                log.warn("HTTP {} {} - Status: {} - Duration: {}ms",
                        method, fullUrl, status, duration);
            } else {
                log.info("HTTP {} {} - Status: {} - Duration: {}ms",
                        method, fullUrl, status, duration);
            }

            // Copiar el contenido de la respuesta al output stream original
            wrappedResponse.copyBodyToResponse();
        }
    }

    /**
     * Determina si el filtro debe ser omitido para ciertos paths.
     * Se excluyen:
     * - Endpoints de Actuator (monitoreo interno)
     * - Archivos estáticos (CSS, JS, imágenes)
     * - Directorio de uploads
     *
     * @param request La petición HTTP
     * @return true si el filtro debe omitirse, false en caso contrario
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/actuator/") ||
               path.startsWith("/uploads/") ||
               path.endsWith(".css") ||
               path.endsWith(".js") ||
               path.endsWith(".ico") ||
               path.endsWith(".png") ||
               path.endsWith(".jpg") ||
               path.endsWith(".jpeg") ||
               path.endsWith(".gif") ||
               path.endsWith(".webp");
    }
}

