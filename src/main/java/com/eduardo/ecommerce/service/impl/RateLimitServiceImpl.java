package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.config.RateLimitConfig;
import com.eduardo.ecommerce.service.RateLimitService;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implementación del servicio de Rate Limiting
 *
 * CRÍTICO-007 FIX: Protección robusta contra ataques de fuerza bruta
 *
 * Características implementadas:
 * - Rate limiting por IP con ventana deslizante
 * - Bloqueo progresivo tras múltiples intentos fallidos
 * - Rate limiting específico por tipo de endpoint
 * - Limpieza automática de entradas expiradas
 * - Logs de seguridad detallados
 *
 * @author Sistema de Seguridad
 * @since CRÍTICO-007 fix
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitServiceImpl implements RateLimitService {

    private final RateLimitConfig rateLimitConfig;

    // ====================================================================
    // CACHES PARA DIFERENTES TIPOS DE RATE LIMITING
    // ====================================================================

    // Cache para intentos de login fallidos por IP
    private final Cache<String, AttemptInfo> loginAttemptsCache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofMinutes(60))
            .build();

    // Cache para bloqueos de login por IP
    private final Cache<String, LocalDateTime> loginLockoutCache = Caffeine.newBuilder()
            .maximumSize(5_000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();

    // Cache para rate limiting de API general
    private final Cache<String, RequestCounter> apiRateLimitCache = Caffeine.newBuilder()
            .maximumSize(50_000)
            .expireAfterWrite(Duration.ofMinutes(5))
            .build();

    // Cache para endpoints de autenticación específicos
    private final Cache<String, RequestCounter> authEndpointCache = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterWrite(Duration.ofMinutes(10))
            .build();

    // Cache para reset de contraseña
    private final Cache<String, RequestCounter> passwordResetCache = Caffeine.newBuilder()
            .maximumSize(5_000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();

    // Cache para registro de usuarios
    private final Cache<String, RequestCounter> registerCache = Caffeine.newBuilder()
            .maximumSize(5_000)
            .expireAfterWrite(Duration.ofHours(2))
            .build();

    // ====================================================================
    // IMPLEMENTACIÓN DE LOGIN RATE LIMITING
    // ====================================================================

    @Override
    public boolean isLoginAllowed(String clientIp, String email) {
        String key = generateLoginKey(clientIp, email);

        // Verificar si está en período de bloqueo
        LocalDateTime lockoutEnd = loginLockoutCache.getIfPresent(key);
        if (lockoutEnd != null && LocalDateTime.now().isBefore(lockoutEnd)) {
            long remainingSeconds = LocalDateTime.now().until(lockoutEnd, ChronoUnit.SECONDS);
            log.warn("🚫 Login bloqueado para IP: {} - Tiempo restante: {} segundos", clientIp, remainingSeconds);
            return false;
        }

        // Verificar intentos en la ventana actual
        AttemptInfo attempts = loginAttemptsCache.getIfPresent(key);
        if (attempts == null) {
            return true; // Primera vez o ventana expirada
        }

        // Limpiar intentos si la ventana ha expirado
        if (attempts.isWindowExpired(rateLimitConfig.getLoginWindow())) {
            loginAttemptsCache.invalidate(key);
            return true;
        }

        boolean allowed = attempts.getCount() < rateLimitConfig.getLoginMaxAttempts();

        if (!allowed) {
            log.warn("🚫 Rate limit excedido para login - IP: {}, Email: {}, Intentos: {}",
                     clientIp, email, attempts.getCount());
        }

        return allowed;
    }

    @Override
    public void recordFailedLogin(String clientIp, String email) {
        String key = generateLoginKey(clientIp, email);

        AttemptInfo attempts = loginAttemptsCache.getIfPresent(key);
        if (attempts == null || attempts.isWindowExpired(rateLimitConfig.getLoginWindow())) {
            attempts = new AttemptInfo();
        }

        attempts.increment();
        loginAttemptsCache.put(key, attempts);

        // Si excede el límite, aplicar bloqueo
        if (attempts.getCount() >= rateLimitConfig.getLoginMaxAttempts()) {
            LocalDateTime lockoutEnd = LocalDateTime.now().plus(rateLimitConfig.getLoginLockout());
            loginLockoutCache.put(key, lockoutEnd);

            log.error("🔒 IP bloqueada por múltiples intentos fallidos - IP: {}, Email: {}, Intentos: {}, Bloqueo hasta: {}",
                      clientIp, email, attempts.getCount(), lockoutEnd);
        } else {
            log.warn("⚠️ Intento de login fallido - IP: {}, Email: {}, Intentos: {}/{}",
                     clientIp, email, attempts.getCount(), rateLimitConfig.getLoginMaxAttempts());
        }
    }

    @Override
    public void recordSuccessfulLogin(String clientIp, String email) {
        String key = generateLoginKey(clientIp, email);

        // Limpiar intentos fallidos y bloqueos
        loginAttemptsCache.invalidate(key);
        loginLockoutCache.invalidate(key);

        log.info("✅ Login exitoso - Límites limpiados para IP: {}, Email: {}", clientIp, email);
    }

    // ====================================================================
    // IMPLEMENTACIÓN DE API RATE LIMITING
    // ====================================================================

    @Override
    public boolean isApiCallAllowed(String clientIp, String endpoint) {
        String key = "api:" + clientIp;

        RequestCounter counter = apiRateLimitCache.getIfPresent(key);
        if (counter == null || counter.isWindowExpired(rateLimitConfig.getApiWindow())) {
            counter = new RequestCounter(rateLimitConfig.getApiRequestsPerMinute());
        }

        boolean allowed = counter.tryConsume();
        apiRateLimitCache.put(key, counter);

        if (!allowed) {
            log.warn("🚫 API rate limit excedido - IP: {}, Endpoint: {}", clientIp, endpoint);
        }

        return allowed;
    }

    @Override
    public boolean isAuthEndpointAllowed(String clientIp, String endpoint) {
        String key = "auth:" + clientIp + ":" + endpoint;

        RequestCounter counter = authEndpointCache.getIfPresent(key);
        if (counter == null || counter.isWindowExpired(rateLimitConfig.getAuthWindow())) {
            counter = new RequestCounter(rateLimitConfig.getAuthRequestsPerMinute());
        }

        boolean allowed = counter.tryConsume();
        authEndpointCache.put(key, counter);

        if (!allowed) {
            log.warn("🚫 Auth endpoint rate limit excedido - IP: {}, Endpoint: {}", clientIp, endpoint);
        }

        return allowed;
    }

    @Override
    public boolean isPasswordResetAllowed(String clientIp, String email) {
        String key = "reset:" + clientIp + ":" + email;

        RequestCounter counter = passwordResetCache.getIfPresent(key);
        if (counter == null || counter.isWindowExpired(rateLimitConfig.getPasswordResetWindow())) {
            counter = new RequestCounter(rateLimitConfig.getPasswordResetRequestsPerHour());
        }

        boolean allowed = counter.tryConsume();
        passwordResetCache.put(key, counter);

        if (!allowed) {
            log.warn("🚫 Password reset rate limit excedido - IP: {}, Email: {}", clientIp, email);
        }

        return allowed;
    }

    @Override
    public boolean isRegisterAllowed(String clientIp) {
        String key = "register:" + clientIp;

        RequestCounter counter = registerCache.getIfPresent(key);
        if (counter == null || counter.isWindowExpired(rateLimitConfig.getRegisterWindow())) {
            counter = new RequestCounter(rateLimitConfig.getRegisterRequestsPerHour());
        }

        boolean allowed = counter.tryConsume();
        registerCache.put(key, counter);

        if (!allowed) {
            log.warn("🚫 Register rate limit excedido - IP: {}", clientIp);
        }

        return allowed;
    }

    // ====================================================================
    // MÉTODOS UTILITARIOS
    // ====================================================================

    @Override
    public long getRemainingLockoutTime(String clientIp) {
        String key = "login:" + clientIp;
        LocalDateTime lockoutEnd = loginLockoutCache.getIfPresent(key);

        if (lockoutEnd == null || LocalDateTime.now().isAfter(lockoutEnd)) {
            return 0;
        }

        return LocalDateTime.now().until(lockoutEnd, ChronoUnit.SECONDS);
    }

    @Override
    public void clearRateLimits(String clientIp) {
        loginAttemptsCache.asMap().entrySet().removeIf(entry -> entry.getKey().contains(clientIp));
        loginLockoutCache.asMap().entrySet().removeIf(entry -> entry.getKey().contains(clientIp));
        apiRateLimitCache.asMap().entrySet().removeIf(entry -> entry.getKey().contains(clientIp));
        authEndpointCache.asMap().entrySet().removeIf(entry -> entry.getKey().contains(clientIp));
        passwordResetCache.asMap().entrySet().removeIf(entry -> entry.getKey().contains(clientIp));
        registerCache.asMap().entrySet().removeIf(entry -> entry.getKey().contains(clientIp));

        log.info("🧹 Rate limits limpiados para IP: {}", clientIp);
    }

    private String generateLoginKey(String clientIp, String email) {
        return "login:" + clientIp + ":" + (email != null ? email : "unknown");
    }

    // ====================================================================
    // CLASES INTERNAS PARA TRACKING
    // ====================================================================

    /**
     * Información de intentos de login con ventana temporal
     */
    private static class AttemptInfo {
        private final AtomicInteger count = new AtomicInteger(0);
        private final LocalDateTime createdAt = LocalDateTime.now();

        public void increment() {
            count.incrementAndGet();
        }

        public int getCount() {
            return count.get();
        }

        public boolean isWindowExpired(Duration window) {
            return LocalDateTime.now().isAfter(createdAt.plus(window));
        }
    }

    /**
     * Contador de requests con ventana deslizante
     */
    private static class RequestCounter {
        private final int maxRequests;
        private final AtomicInteger currentCount = new AtomicInteger(0);
        private final LocalDateTime createdAt = LocalDateTime.now();

        public RequestCounter(int maxRequests) {
            this.maxRequests = maxRequests;
        }

        public boolean tryConsume() {
            return currentCount.incrementAndGet() <= maxRequests;
        }

        public boolean isWindowExpired(Duration window) {
            return LocalDateTime.now().isAfter(createdAt.plus(window));
        }
    }
}
