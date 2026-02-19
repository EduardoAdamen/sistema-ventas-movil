package com.eduardo.ecommerce.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Configuración de Rate Limiting
 *
 * CRÍTICO-007 FIX: Protección contra ataques de fuerza bruta
 *
 * Características:
 * - Rate limiting por IP y por usuario
 * - Configuración dinámica via variables de entorno
 * - Cache distribuido para escalabilidad
 * - Diferentes límites por endpoint
 * - Logs de seguridad detallados
 *
 * @author Sistema de Seguridad
 * @since CRÍTICO-007 fix
 */
@Slf4j
@Data
@Configuration
public class RateLimitConfig {

    // ====================================================================
    // CONFIGURACIÓN DE LÍMITES DE LOGIN
    // ====================================================================

    @Value("${security.rate-limit.login.attempts:5}")
    private int loginMaxAttempts;

    @Value("${security.rate-limit.login.window-minutes:15}")
    private int loginWindowMinutes;

    @Value("${security.rate-limit.login.lockout-minutes:30}")
    private int loginLockoutMinutes;

    // ====================================================================
    // CONFIGURACIÓN DE LÍMITES GENERALES POR API
    // ====================================================================

    @Value("${security.rate-limit.api.requests-per-minute:100}")
    private int apiRequestsPerMinute;

    @Value("${security.rate-limit.api.burst-capacity:20}")
    private int apiBurstCapacity;

    // ====================================================================
    // CONFIGURACIÓN DE LÍMITES POR ENDPOINT SENSIBLE
    // ====================================================================

    @Value("${security.rate-limit.auth.requests-per-minute:10}")
    private int authRequestsPerMinute;

    @Value("${security.rate-limit.password-reset.requests-per-hour:3}")
    private int passwordResetRequestsPerHour;

    @Value("${security.rate-limit.register.requests-per-hour:5}")
    private int registerRequestsPerHour;

    // ====================================================================
    // CONFIGURACIÓN DE CACHE PARA RATE LIMITING
    // ====================================================================

    @Bean("rateLimitCacheManager")
    public CacheManager rateLimitCacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();

        // Configuración específica para rate limiting
        // TTL más corto y tamaño máximo para seguridad
        cacheManager.setCaffeine(Caffeine.newBuilder()
            .maximumSize(10_000) // Máximo 10k entradas en memoria
            .expireAfterWrite(Duration.ofHours(1)) // TTL de 1 hora
            .recordStats() // Para monitoreo
        );

        // Crear caches específicos
        cacheManager.setCacheNames(java.util.Arrays.asList(
            "login-attempts",
            "api-rate-limit",
            "auth-rate-limit",
            "password-reset-limit",
            "register-limit"
        ));

        log.info("✅ Rate Limit Cache Manager configurado:");
        log.info("   📊 Tamaño máximo: 10,000 entradas");
        log.info("   ⏱️ TTL: 1 hora");
        log.info("   📈 Stats habilitados para monitoreo");

        return cacheManager;
    }

    /**
     * Log de configuración de rate limiting al arranque
     */
    public void logRateLimitConfiguration() {
        log.info("🛡️ Configuración de Rate Limiting:");
        log.info("   🔐 Login: {} intentos en {} minutos, bloqueo {} minutos",
                 loginMaxAttempts, loginWindowMinutes, loginLockoutMinutes);
        log.info("   🌐 API general: {} req/min, burst: {}",
                 apiRequestsPerMinute, apiBurstCapacity);
        log.info("   🔑 Auth endpoints: {} req/min", authRequestsPerMinute);
        log.info("   🔄 Password reset: {} req/hora", passwordResetRequestsPerHour);
        log.info("   👤 Register: {} req/hora", registerRequestsPerHour);
    }

    // ====================================================================
    // GETTERS PARA INYECCIÓN EN SERVICIOS
    // ====================================================================

    public Duration getLoginWindow() {
        return Duration.ofMinutes(loginWindowMinutes);
    }

    public Duration getLoginLockout() {
        return Duration.ofMinutes(loginLockoutMinutes);
    }

    public Duration getApiWindow() {
        return Duration.ofMinutes(1);
    }

    public Duration getAuthWindow() {
        return Duration.ofMinutes(1);
    }

    public Duration getPasswordResetWindow() {
        return Duration.ofHours(1);
    }

    public Duration getRegisterWindow() {
        return Duration.ofHours(1);
    }
}
