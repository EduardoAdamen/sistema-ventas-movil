package com.eduardo.ecommerce.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configuración centralizada de CORS
 *
 * CRÍTICO-003 FIX: Gestión segura y dinámica de CORS mediante variables de entorno
 *
 * Características de seguridad:
 * - Orígenes configurable via variables de entorno
 * - Sin IP hardcodeadas
 * - Validación de configuración al arranque
 * - Soporte para múltiples entornos (dev/prod)
 * - Logs de seguridad detallados
 *
 * Variables de configuración:
 * - CORS_ALLOWED_ORIGINS: Lista de orígenes permitidos (separados por coma)
 * - CORS_ALLOWED_METHODS: Métodos HTTP permitidos
 * - CORS_ALLOWED_HEADERS: Headers permitidos
 * - CORS_ALLOW_CREDENTIALS: Si permite envío de credenciales
 *
 * @author Sistema de Seguridad
 * @since CRÍTICO-003 fix
 */
@Slf4j
@Configuration
public class CorsConfig {

    @Value("${app.cors.allowed-origins:}")
    private String allowedOrigins;

    @Value("${app.cors.allowed-methods:GET,POST,PUT,PATCH,DELETE,OPTIONS}")
    private String allowedMethods;

    @Value("${app.cors.allowed-headers:*}")
    private String allowedHeaders;

    @Value("${app.cors.allow-credentials:true}")
    private boolean allowCredentials;

    @Value("${app.cors.max-age:3600}")
    private long maxAge;

    /**
     * Configuración centralizada de CORS para toda la aplicación
     * Se aplica a través del SecurityFilterChain
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Configurar orígenes permitidos
        List<String> origins = parseAllowedOrigins();
        if (origins.isEmpty()) {
            log.warn("⚠️  CORS: No hay orígenes configurados - Se denegará el acceso desde navegadores");
            return new UrlBasedCorsConfigurationSource(); // CORS deshabilitado
        }

        configuration.setAllowedOrigins(origins);
        log.info("✅ CORS: Orígenes configurados: {}", origins);

        // Configurar métodos permitidos
        List<String> methods = Arrays.asList(allowedMethods.split(","));
        configuration.setAllowedMethods(methods);
        log.info("✅ CORS: Métodos permitidos: {}", methods);

        // Configurar headers permitidos
        if ("*".equals(allowedHeaders)) {
            configuration.setAllowedHeaders(List.of("*"));
            log.info("✅ CORS: Headers: Todos los headers permitidos");
        } else {
            List<String> headers = Arrays.asList(allowedHeaders.split(","));
            configuration.setAllowedHeaders(headers);
            log.info("✅ CORS: Headers permitidos: {}", headers);
        }

        // Configurar credenciales
        configuration.setAllowCredentials(allowCredentials);
        if (allowCredentials) {
            log.info("✅ CORS: Credenciales habilitadas (cookies/auth headers)");

            // VALIDACIÓN DE SEGURIDAD: Si allowCredentials=true, NO se puede usar "*" en origins
            if (origins.contains("*")) {
                log.error("❌ CORS: CONFIGURACIÓN INSEGURA - allowCredentials=true con origins='*'");
                throw new IllegalStateException("No se puede usar allowCredentials=true con origins='*'. Especifica orígenes exactos.");
            }
        } else {
            log.info("✅ CORS: Credenciales deshabilitadas");
        }

        // Configurar cache
        configuration.setMaxAge(maxAge);
        log.info("✅ CORS: Cache de preflight: {} segundos", maxAge);

        // Aplicar configuración a todas las rutas API
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        source.registerCorsConfiguration("/uploads/**", configuration); // Para archivos estáticos

        return source;
    }

    /**
     * Parsea la lista de orígenes permitidos desde la variable de entorno
     */
    private List<String> parseAllowedOrigins() {
        if (!StringUtils.hasText(allowedOrigins)) {
            log.warn("⚠️  Variable CORS_ALLOWED_ORIGINS no configurada");
            return List.of();
        }

        List<String> origins = Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(StringUtils::hasText)
            .map(this::validateOrigin)
            .toList();

        return origins;
    }

    /**
     * Valida que un origen tenga el formato correcto
     */
    private String validateOrigin(String origin) {
        // Permitir localhost para desarrollo
        if (origin.startsWith("http://localhost:") || origin.startsWith("https://localhost:")) {
            return origin;
        }

        // Para producción, validar que use HTTPS
        if (origin.startsWith("http://") && !origin.contains("localhost")) {
            log.warn("⚠️  CORS: Origen inseguro (HTTP en producción): {}", origin);
        }

        // Validar formato básico de URL
        if (!origin.startsWith("http://") && !origin.startsWith("https://")) {
            log.error("❌ CORS: Origen con formato inválido: {}", origin);
            throw new IllegalArgumentException("Origen CORS inválido: " + origin);
        }

        return origin;
    }
}
