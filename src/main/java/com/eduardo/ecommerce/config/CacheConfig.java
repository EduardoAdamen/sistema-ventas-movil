package com.eduardo.ecommerce.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;

import java.time.Duration;
import java.util.List;

/**
 * Configuración de Cache con Caffeine
 *
 * Caches específicos para diferentes tipos de datos:
 * - Dashboard: datos que cambian poco, cachear más tiempo
 * - Productos: balance entre frescura y performance
 * - Notificaciones: por usuario, TTL corto
 *
 * @author Sistema de Performance
 * @since MEDIO-014 fix
 */
@Slf4j
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    @Primary
    public CacheManager cacheManager() {
        log.info("🚀 Configurando CacheManager con caches específicos (MEDIO-014)");

        SimpleCacheManager cacheManager = new SimpleCacheManager();

        cacheManager.setCaches(List.of(
            // ============================================
            // CACHES DE DASHBOARD (queries pesadas)
            // ============================================

            // Resumen del dashboard - 5 minutos
            buildCache("dashboardSummary", 10, 5),

            // Productos más vendidos - 10 minutos
            buildCache("topProducts", 50, 10),

            // Ventas mensuales - 15 minutos (datos históricos)
            buildCache("monthlySales", 20, 15),

            // Clientes recientes - 2 minutos
            buildCache("recentCustomers", 20, 2),

            // Productos con bajo stock - 5 minutos
            buildCache("lowStockProducts", 20, 5),

            // ============================================
            // CACHES DE PRODUCTOS
            // ============================================

            // Productos destacados - 30 minutos
            buildCache("featuredProducts", 100, 30),

            // Productos por ID - 10 minutos
            buildCache("productos", 500, 10),

            // Estadísticas por categoría - 15 minutos
            buildCache("categoryStats", 50, 15),

            // ============================================
            // CACHES DE CATEGORÍAS Y MARCAS
            // ============================================

            // Categorías - 1 hora (cambian poco)
            buildCache("categorias", 100, 60),

            // Marcas - 1 hora (cambian poco)
            buildCache("marcas", 100, 60),

            // ============================================
            // CACHES DE NOTIFICACIONES (por usuario)
            // ============================================

            // Stats de notificaciones por usuario - 30 segundos
            buildCache("notificationStats", 1000, 1)
        ));

        log.info("✅ CacheManager configurado con {} caches", cacheManager.getCacheNames().size());
        return cacheManager;
    }

    /**
     * Construye un cache de Caffeine con configuración específica
     *
     * @param name Nombre del cache
     * @param maxSize Tamaño máximo de entradas
     * @param expirationMinutes Tiempo de expiración en minutos
     * @return CaffeineCache configurado
     */
    private CaffeineCache buildCache(String name, int maxSize, int expirationMinutes) {
        log.debug("Configurando cache '{}': maxSize={}, expiration={}min", name, maxSize, expirationMinutes);

        return new CaffeineCache(name, Caffeine.newBuilder()
            .maximumSize(maxSize)
            .expireAfterWrite(Duration.ofMinutes(expirationMinutes))
            .recordStats() // Habilitar estadísticas para monitoreo
            .build());
    }
}
