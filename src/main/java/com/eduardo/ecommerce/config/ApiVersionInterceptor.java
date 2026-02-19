package com.eduardo.ecommerce.config;

import com.eduardo.ecommerce.annotation.DeprecatedEndpoint;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.lang.reflect.Method;

/**
 * MEDIO-013 FIX: Interceptor para manejo de versionamiento de API y deprecación
 */
@Slf4j
@Component
public class ApiVersionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                            HttpServletResponse response,
                            Object handler) {

        String path = request.getRequestURI();

        // ✅ Agregar header de versión actual para todos los requests API
        if (path.startsWith("/api/")) {
            response.setHeader("X-API-Version", "v1");
            response.setHeader("X-API-Supported-Versions", "v1");
        }

        // ✅ Verificar si el endpoint está marcado como deprecado
        if (handler instanceof HandlerMethod) {
            HandlerMethod handlerMethod = (HandlerMethod) handler;
            Method method = handlerMethod.getMethod();

            DeprecatedEndpoint deprecatedAnnotation = method.getAnnotation(DeprecatedEndpoint.class);
            if (deprecatedAnnotation != null) {
                addDeprecationHeaders(response, deprecatedAnnotation, path);
                logDeprecatedUsage(request, deprecatedAnnotation);
            }
        }

        return true;
    }

    private void addDeprecationHeaders(HttpServletResponse response,
                                     DeprecatedEndpoint annotation,
                                     String path) {

        response.setHeader("Deprecation", "true");

        if (!annotation.sunsetDate().isEmpty()) {
            // Formato RFC 7234
            response.setHeader("Sunset", annotation.sunsetDate());
        }

        if (!annotation.successor().isEmpty()) {
            response.setHeader("Link", String.format("<%s>; rel=\"successor-version\"",
                                                     annotation.successor()));
        }

        response.setHeader("X-Deprecation-Notice", annotation.message());

        if (!annotation.since().isEmpty()) {
            response.setHeader("X-Deprecated-Since", annotation.since());
        }
    }

    private void logDeprecatedUsage(HttpServletRequest request, DeprecatedEndpoint annotation) {
        String clientIp = getClientIp(request);
        String userAgent = request.getHeader("User-Agent");
        String path = request.getRequestURI();

        log.warn("⚠️ DEPRECATED ENDPOINT USAGE | path={} | ip={} | user-agent={} | message={}",
                 path, clientIp, userAgent, annotation.message());
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }
}
