package com.eduardo.ecommerce.service;

/**
 * Servicio de Rate Limiting
 *
 * CRÍTICO-007 FIX: Gestión de límites de velocidad para protección contra ataques
 *
 * @since CRÍTICO-007 fix
 */
public interface RateLimitService {

    /**
     * Verifica si el login está permitido para la IP dada
     *
     * @param clientIp IP del cliente
     * @param email Email del usuario (opcional)
     * @return true si está permitido, false si excede el límite
     */
    boolean isLoginAllowed(String clientIp, String email);

    /**
     * Registra un intento de login fallido
     *
     * @param clientIp IP del cliente
     * @param email Email del usuario
     */
    void recordFailedLogin(String clientIp, String email);

    /**
     * Registra un login exitoso (limpia contadores)
     *
     * @param clientIp IP del cliente
     * @param email Email del usuario
     */
    void recordSuccessfulLogin(String clientIp, String email);

    /**
     * Verifica rate limit general para APIs
     *
     * @param clientIp IP del cliente
     * @param endpoint Endpoint accedido
     * @return true si está permitido
     */
    boolean isApiCallAllowed(String clientIp, String endpoint);

    /**
     * Verifica rate limit específico para endpoints de autenticación
     *
     * @param clientIp IP del cliente
     * @param endpoint Endpoint de auth accedido
     * @return true si está permitido
     */
    boolean isAuthEndpointAllowed(String clientIp, String endpoint);

    /**
     * Verifica rate limit para reset de contraseña
     *
     * @param clientIp IP del cliente
     * @param email Email del usuario
     * @return true si está permitido
     */
    boolean isPasswordResetAllowed(String clientIp, String email);

    /**
     * Verifica rate limit para registro de usuarios
     *
     * @param clientIp IP del cliente
     * @return true si está permitido
     */
    boolean isRegisterAllowed(String clientIp);

    /**
     * Obtiene información sobre el bloqueo actual
     *
     * @param clientIp IP del cliente
     * @return tiempo restante de bloqueo en segundos, 0 si no está bloqueado
     */
    long getRemainingLockoutTime(String clientIp);

    /**
     * Limpia todos los límites para una IP (uso administrativo)
     *
     * @param clientIp IP del cliente
     */
    void clearRateLimits(String clientIp);
}
