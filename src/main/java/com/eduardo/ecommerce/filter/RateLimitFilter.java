package com.eduardo.ecommerce.filter;

import com.eduardo.ecommerce.service.RateLimitService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Filtro de Rate Limiting
 *
 * CRÍTICO-007 FIX: Filtro que intercepta requests para aplicar rate limiting
 *
 * Se ejecuta antes del controlador para proteger endpoints sensibles
 *
 * @author Sistema de Seguridad
 * @since CRÍTICO-007 fix
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                  HttpServletResponse response,
                                  FilterChain filterChain) throws ServletException, IOException {

        String clientIp = getClientIpAddress(request);
        String requestURI = request.getRequestURI();
        String method = request.getMethod();

        // Solo aplicar rate limiting a endpoints específicos
        if (shouldApplyRateLimit(requestURI, method)) {

            boolean allowed = checkRateLimit(clientIp, requestURI, method);

            if (!allowed) {
                handleRateLimitExceeded(response, clientIp, requestURI);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Determina si se debe aplicar rate limiting al endpoint
     */
    private boolean shouldApplyRateLimit(String uri, String method) {
        // Rate limiting para endpoints de autenticación
        if (uri.startsWith("/api/v1/auth/")) {
            return true;
        }

        // Rate limiting para endpoints de admin
        if (uri.startsWith("/api/v1/admin/")) {
            return true;
        }

        // Rate limiting para endpoints sensibles de API
        if (uri.startsWith("/api/v1/") && ("POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method))) {
            return true;
        }

        return false;
    }

    /**
     * Verifica los límites según el tipo de endpoint
     */
    private boolean checkRateLimit(String clientIp, String uri, String method) {

        // Rate limiting específico para endpoints de auth
        if (uri.startsWith("/api/v1/auth/")) {

            // Límites específicos para endpoints críticos
            if (uri.equals("/api/v1/auth/login") && "POST".equals(method)) {
                return rateLimitService.isLoginAllowed(clientIp, null);
            }

            if (uri.equals("/api/v1/auth/register") && "POST".equals(method)) {
                return rateLimitService.isRegisterAllowed(clientIp);
            }

            if (uri.equals("/api/v1/auth/forgot-password") && "POST".equals(method)) {
                return rateLimitService.isPasswordResetAllowed(clientIp, null);
            }

            // Rate limiting general para otros endpoints de auth
            return rateLimitService.isAuthEndpointAllowed(clientIp, uri);
        }

        // Rate limiting general para API
        return rateLimitService.isApiCallAllowed(clientIp, uri);
    }

    /**
     * Maneja el caso cuando se excede el rate limit
     */
    private void handleRateLimitExceeded(HttpServletResponse response, String clientIp, String uri) throws IOException {

        long remainingTime = rateLimitService.getRemainingLockoutTime(clientIp);

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> errorResponse = Map.of(
            "timestamp", LocalDateTime.now(),
            "status", HttpStatus.TOO_MANY_REQUESTS.value(),
            "error", "Too Many Requests",
            "message", "Rate limit exceeded. Please try again later.",
            "path", uri,
            "retryAfter", Math.max(remainingTime, 60) // Mínimo 1 minuto
        );

        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));

        log.warn("🚫 Rate limit excedido - IP: {}, URI: {}, Retry after: {} seconds",
                 clientIp, uri, remainingTime);
    }

    /**
     * Obtiene la IP real del cliente considerando proxies
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xRealIp = request.getHeader("X-Real-IP");
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        String xForwardedProto = request.getHeader("X-Forwarded-Proto");

        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            // X-Forwarded-For puede contener múltiples IPs separadas por coma
            return xForwardedFor.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }
}
