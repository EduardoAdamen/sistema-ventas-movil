package com.eduardo.ecommerce.controller;

import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * ✅ MEDIO-014 FIX: Controlador para monitoreo y gestión de caches
 *
 * Endpoints para:
 * - Ver estadísticas de cache (hit rate, miss rate, etc.)
 * - Limpiar caches específicos o todos
 * - Diagnóstico de performance
 *
 * @author Sistema de Performance
 * @since MEDIO-014 fix
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/admin/cache")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class CacheAdminController {

    private final CacheManager cacheManager;

    /**
     * Obtiene estadísticas de todos los caches
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        log.debug("📊 Obteniendo estadísticas de cache");

        Map<String, Object> allStats = new HashMap<>();

        cacheManager.getCacheNames().forEach(name -> {
            org.springframework.cache.Cache springCache = cacheManager.getCache(name);
            if (springCache != null) {
                Object nativeCache = springCache.getNativeCache();

                if (nativeCache instanceof Cache<?, ?>) {
                    @SuppressWarnings("unchecked")
                    Cache<Object, Object> caffeineCache = (Cache<Object, Object>) nativeCache;
                    var stats = caffeineCache.stats();

                    Map<String, Object> cacheStats = new HashMap<>();
                    cacheStats.put("size", caffeineCache.estimatedSize());
                    cacheStats.put("hitCount", stats.hitCount());
                    cacheStats.put("missCount", stats.missCount());
                    cacheStats.put("hitRate", String.format("%.2f%%", stats.hitRate() * 100));
                    cacheStats.put("evictionCount", stats.evictionCount());
                    cacheStats.put("loadSuccessCount", stats.loadSuccessCount());
                    cacheStats.put("averageLoadPenaltyMs", String.format("%.2f", stats.averageLoadPenalty() / 1_000_000.0));

                    allStats.put(name, cacheStats);
                }
            }
        });

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalCaches", cacheManager.getCacheNames().size());
        summary.put("cacheNames", cacheManager.getCacheNames());
        allStats.put("_summary", summary);

        return ResponseEntity.ok(allStats);
    }

    /**
     * Obtiene estadísticas de un cache específico
     */
    @GetMapping("/stats/{cacheName}")
    public ResponseEntity<Map<String, Object>> getCacheStatsByName(@PathVariable String cacheName) {
        log.debug("📊 Obteniendo estadísticas del cache: {}", cacheName);

        org.springframework.cache.Cache springCache = cacheManager.getCache(cacheName);
        if (springCache == null) {
            return ResponseEntity.notFound().build();
        }

        Object nativeCache = springCache.getNativeCache();
        Map<String, Object> cacheStats = new HashMap<>();

        if (nativeCache instanceof Cache<?, ?>) {
            @SuppressWarnings("unchecked")
            Cache<Object, Object> caffeineCache = (Cache<Object, Object>) nativeCache;
            var stats = caffeineCache.stats();

            cacheStats.put("name", cacheName);
            cacheStats.put("size", caffeineCache.estimatedSize());
            cacheStats.put("hitCount", stats.hitCount());
            cacheStats.put("missCount", stats.missCount());
            cacheStats.put("hitRate", String.format("%.2f%%", stats.hitRate() * 100));
            cacheStats.put("missRate", String.format("%.2f%%", stats.missRate() * 100));
            cacheStats.put("evictionCount", stats.evictionCount());
        }

        return ResponseEntity.ok(cacheStats);
    }

    /**
     * Limpia todos los caches
     */
    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, Object>> clearAllCaches() {
        log.info("🗑️ Limpiando todos los caches...");

        int clearedCount = 0;
        for (String name : cacheManager.getCacheNames()) {
            org.springframework.cache.Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
                clearedCount++;
            }
        }

        log.info("✅ {} caches limpiados", clearedCount);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Todos los caches han sido limpiados");
        response.put("clearedCaches", clearedCount);
        response.put("cacheNames", cacheManager.getCacheNames());

        return ResponseEntity.ok(response);
    }

    /**
     * Limpia un cache específico
     */
    @DeleteMapping("/clear/{cacheName}")
    public ResponseEntity<Map<String, Object>> clearCache(@PathVariable String cacheName) {
        log.info("🗑️ Limpiando cache: {}", cacheName);

        org.springframework.cache.Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return ResponseEntity.notFound().build();
        }

        cache.clear();

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Cache '" + cacheName + "' ha sido limpiado");
        response.put("cacheName", cacheName);

        return ResponseEntity.ok(response);
    }

    /**
     * Lista todos los caches disponibles
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listCaches() {
        Map<String, Object> response = new HashMap<>();
        response.put("caches", cacheManager.getCacheNames());
        response.put("count", cacheManager.getCacheNames().size());
        return ResponseEntity.ok(response);
    }
}
