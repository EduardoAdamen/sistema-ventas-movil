# 🟢 MEDIO #014: Cache en Dashboard y Productos Destacados

## Problema
```java
// DashboardController o similar
@GetMapping("/top-products")
public ResponseEntity<List<TopProductDto>> getTopProducts() {
    return ResponseEntity.ok(dashboardService.getTopSellingProducts());
    // ❌ Query pesada que se ejecuta en cada request
    // ❌ Sin @Cacheable - se recalcula cada vez
}
```

## Impacto
- Queries pesadas repetidas innecesariamente
- Carga excesiva en base de datos
- Tiempos de respuesta lentos
- Datos del dashboard no cambian cada segundo

---

## Solución

### 1. Verificar Configuración de Cache (Ya existe CacheConfig)

```java
// CacheConfig.java (ya debería existir)
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        cacheManager.setCaffeine(Caffeine.newBuilder()
            .maximumSize(500)
            .expireAfterWrite(Duration.ofMinutes(10))
            .recordStats());
        return cacheManager;
    }
}
```

### 2. Agregar Dependencia Caffeine (si no existe)

```xml
<!-- pom.xml -->
<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
</dependency>
```

### 3. Aplicar Cache en DashboardService

```java
// DashboardServiceImpl.java
@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardServiceImpl implements DashboardService {

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;

    // ✅ Cache de productos más vendidos - expira cada 10 minutos
    @Override
    @Cacheable(value = "topProducts", key = "'top-' + #limit")
    public List<TopProductDto> getTopSellingProducts(int limit) {
        log.debug("Calculando top {} productos (no cacheado)", limit);
        return pedidoRepository.findTopSellingProducts(limit);
    }

    // ✅ Cache de estadísticas del día - expira cada 5 minutos
    @Override
    @Cacheable(value = "dailyStats", key = "#fecha.toString()")
    public DashboardStatsDto getDailyStats(LocalDate fecha) {
        log.debug("Calculando estadísticas de {} (no cacheado)", fecha);
        return calculateDailyStats(fecha);
    }

    // ✅ Cache de productos destacados - expira cada 30 minutos
    @Override
    @Cacheable(value = "featuredProducts")
    public List<ProductoDto> getFeaturedProducts() {
        log.debug("Obteniendo productos destacados (no cacheado)");
        return productoRepository.findByDestacadoTrue()
            .stream()
            .map(this::mapToDto)
            .collect(Collectors.toList());
    }

    // ✅ Cache de categorías con conteo - expira cada 15 minutos
    @Override
    @Cacheable(value = "categoryStats")
    public List<CategoryStatsDto> getCategoryStats() {
        log.debug("Calculando estadísticas por categoría (no cacheado)");
        return productoRepository.countByCategoria();
    }

    // ✅ Invalidar cache cuando se crea un pedido
    @CacheEvict(value = {"topProducts", "dailyStats"}, allEntries = true)
    public void evictStatsCache() {
        log.debug("Cache de estadísticas invalidado");
    }
}
```

### 4. Configuración de Caches Específicos

```java
// CacheConfig.java - Versión mejorada
@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();
        
        cacheManager.setCaches(List.of(
            // Productos más vendidos - 10 minutos
            buildCache("topProducts", 100, 10),
            
            // Estadísticas diarias - 5 minutos
            buildCache("dailyStats", 50, 5),
            
            // Productos destacados - 30 minutos
            buildCache("featuredProducts", 50, 30),
            
            // Estadísticas por categoría - 15 minutos
            buildCache("categoryStats", 20, 15),
            
            // Productos por ID - 1 hora
            buildCache("productos", 500, 60),
            
            // Categorías - 1 hora
            buildCache("categorias", 100, 60)
        ));
        
        return cacheManager;
    }

    private CaffeineCache buildCache(String name, int maxSize, int expirationMinutes) {
        return new CaffeineCache(name, Caffeine.newBuilder()
            .maximumSize(maxSize)
            .expireAfterWrite(Duration.ofMinutes(expirationMinutes))
            .recordStats()
            .build());
    }
}
```

### 5. Invalidar Cache en Operaciones de Escritura

```java
// PedidoServiceImpl.java
@Service
@RequiredArgsConstructor
public class PedidoServiceImpl implements PedidoService {

    private final DashboardService dashboardService;

    @Override
    @Transactional
    @CacheEvict(value = {"topProducts", "dailyStats"}, allEntries = true)
    public PedidoDto crearPedido(CrearPedidoDto dto) {
        // Al crear pedido, invalidar cache de estadísticas
        // ...lógica de creación
    }
}

// ProductoServiceImpl.java
@Service
@RequiredArgsConstructor
public class ProductoServiceImpl implements ProductoService {

    @Override
    @Transactional
    @CacheEvict(value = {"productos", "featuredProducts", "categoryStats"}, allEntries = true)
    public ProductoDto update(Integer id, ProductoDto dto) {
        // Al actualizar producto, invalidar caches relacionados
        // ...lógica de actualización
    }
}
```

### 6. Endpoint para Monitoreo de Cache (Opcional)

```java
// AdminController.java
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final CacheManager cacheManager;

    @GetMapping("/cache/stats")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        
        cacheManager.getCacheNames().forEach(name -> {
            Cache cache = cacheManager.getCache(name);
            if (cache != null && cache.getNativeCache() instanceof com.github.benmanes.caffeine.cache.Cache) {
                var caffeineCache = (com.github.benmanes.caffeine.cache.Cache<?, ?>) cache.getNativeCache();
                var cacheStats = caffeineCache.stats();
                stats.put(name, Map.of(
                    "hitCount", cacheStats.hitCount(),
                    "missCount", cacheStats.missCount(),
                    "hitRate", cacheStats.hitRate(),
                    "size", caffeineCache.estimatedSize()
                ));
            }
        });
        
        return ResponseEntity.ok(stats);
    }

    @DeleteMapping("/cache/clear")
    public ResponseEntity<String> clearAllCaches() {
        cacheManager.getCacheNames().forEach(name -> {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        });
        return ResponseEntity.ok("Todos los caches limpiados");
    }
}
```

---

## Test de Validación

```java
@SpringBootTest
class CacheTest {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private CacheManager cacheManager;

    @Test
    void getTopProducts_DebeUsarCache() {
        // Primera llamada - no cacheada
        List<TopProductDto> first = dashboardService.getTopSellingProducts(10);
        
        // Segunda llamada - debe venir del cache
        List<TopProductDto> second = dashboardService.getTopSellingProducts(10);
        
        assertThat(first).isEqualTo(second);
        
        // Verificar que el cache tiene el valor
        Cache cache = cacheManager.getCache("topProducts");
        assertThat(cache).isNotNull();
        assertThat(cache.get("top-10")).isNotNull();
    }
}
```

---

## Pasos de Implementación

1. [ ] Verificar/agregar dependencia Caffeine
2. [ ] Actualizar CacheConfig con caches específicos
3. [ ] Agregar @Cacheable en métodos de DashboardService
4. [ ] Agregar @CacheEvict en operaciones de escritura
5. [ ] Endpoint de monitoreo de cache (opcional)
6. [ ] Tests

---

## Estimación: 1 hora

