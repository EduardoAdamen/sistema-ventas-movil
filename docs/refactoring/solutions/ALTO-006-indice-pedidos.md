# 🟡 ALTO #006: Falta Índice en Tabla Pedidos por fecha_creacion

## Problema
```java
// PedidoRepository.java - Múltiples queries ordenan por fecha
@Query("SELECT p FROM Pedido p WHERE p.cliente.id = :clienteId ORDER BY p.fechaCreacion DESC")
Page<Pedido> findByClienteId(@Param("clienteId") Integer clienteId, Pageable pageable);

// Sin índice, cada query hace un full table scan
```

## Impacto
- Con 100,000 pedidos, cada listado puede tardar segundos
- Full table scans degradan performance de toda la BD
- Bloqueo de otras operaciones

---

## Solución Completa

### 1. Crear Migración SQL

```sql
-- V3__add_performance_indexes.sql
-- Índices para mejorar performance de consultas frecuentes

-- =============================================
-- ÍNDICES EN TABLA PEDIDOS
-- =============================================

-- Índice para ordenar por fecha (consultas de historial)
CREATE INDEX IF NOT EXISTS idx_pedidos_fecha_creacion 
ON pedidos (fecha_creacion DESC);

-- Índice compuesto para filtrar por cliente + ordenar por fecha
CREATE INDEX IF NOT EXISTS idx_pedidos_cliente_fecha 
ON pedidos (cliente_id, fecha_creacion DESC);

-- Índice para filtrar por estado + fecha (reportes)
CREATE INDEX IF NOT EXISTS idx_pedidos_estado_fecha 
ON pedidos (estado, fecha_creacion DESC);

-- Índice para dashboard: pedidos por canal
CREATE INDEX IF NOT EXISTS idx_pedidos_canal_fecha 
ON pedidos (order_channel, fecha_creacion DESC);

-- =============================================
-- ÍNDICES EN TABLA PRODUCTOS
-- =============================================

-- Índice para filtrar por categoría
CREATE INDEX IF NOT EXISTS idx_productos_categoria 
ON productos (categoria_id);

-- Índice para productos activos (consulta frecuente)
CREATE INDEX IF NOT EXISTS idx_productos_activo 
ON productos (activo) WHERE activo = TRUE;

-- Índice para búsqueda por nombre (LIKE queries)
CREATE INDEX IF NOT EXISTS idx_productos_nombre_gin 
ON productos USING gin (nombre gin_trgm_ops);

-- =============================================
-- ÍNDICES EN TABLA USUARIOS
-- =============================================

-- Índice único para email (ya debería existir por constraint)
CREATE UNIQUE INDEX IF NOT EXISTS idx_usuarios_email 
ON usuarios (email);

-- =============================================
-- ÍNDICES EN TABLA DETALLE_PEDIDOS
-- =============================================

-- Índice para reportes: productos más vendidos
CREATE INDEX IF NOT EXISTS idx_detalle_pedidos_producto 
ON detalle_pedidos (producto_id);

-- =============================================
-- ÍNDICES EN TABLA CLIENTES
-- =============================================

-- Índice para buscar cliente por usuario
CREATE INDEX IF NOT EXISTS idx_clientes_usuario 
ON clientes (usuario_id);

-- =============================================
-- VERIFICACIÓN
-- =============================================

-- Verificar índices creados (PostgreSQL)
-- SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'pedidos';
```

### 2. Para MySQL (Alternativa)

```sql
-- V3__add_performance_indexes_mysql.sql
-- Versión para MySQL

-- PEDIDOS
CREATE INDEX idx_pedidos_fecha_creacion ON pedidos (fecha_creacion DESC);
CREATE INDEX idx_pedidos_cliente_fecha ON pedidos (cliente_id, fecha_creacion DESC);
CREATE INDEX idx_pedidos_estado_fecha ON pedidos (estado, fecha_creacion DESC);

-- PRODUCTOS
CREATE INDEX idx_productos_categoria ON productos (categoria_id);
CREATE INDEX idx_productos_activo ON productos (activo);
CREATE FULLTEXT INDEX idx_productos_nombre_ft ON productos (nombre, descripcion);

-- CLIENTES
CREATE INDEX idx_clientes_usuario ON clientes (usuario_id);

-- DETALLE_PEDIDOS
CREATE INDEX idx_detalle_pedidos_producto ON detalle_pedidos (producto_id);
```

### 3. Agregar Hints en Entity (Opcional pero Recomendado)

```java
// Pedido.java
@Entity
@Table(
    name = "pedidos",
    indexes = {
        @Index(name = "idx_pedidos_fecha_creacion", columnList = "fecha_creacion DESC"),
        @Index(name = "idx_pedidos_cliente_fecha", columnList = "cliente_id, fecha_creacion DESC"),
        @Index(name = "idx_pedidos_estado_fecha", columnList = "estado, fecha_creacion DESC")
    }
)
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPedido estado;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    // ... resto de campos
}
```

### 4. Optimizar Queries del Repository

```java
// PedidoRepository.java
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    // ✅ Query optimizada con índice compuesto
    @Query("""
        SELECT p FROM Pedido p 
        WHERE p.cliente.id = :clienteId 
        ORDER BY p.fechaCreacion DESC
    """)
    Page<Pedido> findByClienteIdOrderByFechaCreacionDesc(
        @Param("clienteId") Integer clienteId, 
        Pageable pageable
    );

    // ✅ Query para dashboard con índice de estado
    @Query("""
        SELECT p.estado, COUNT(p) 
        FROM Pedido p 
        WHERE p.fechaCreacion >= :desde 
        GROUP BY p.estado
    """)
    List<Object[]> countByEstadoDesde(@Param("desde") LocalDateTime desde);

    // ✅ Query para reportes con índice de fecha
    @Query(value = """
        SELECT DATE(fecha_creacion) as fecha, 
               COUNT(*) as total, 
               SUM(total) as ventas
        FROM pedidos 
        WHERE fecha_creacion BETWEEN :desde AND :hasta
        GROUP BY DATE(fecha_creacion)
        ORDER BY fecha DESC
    """, nativeQuery = true)
    List<Object[]> getVentasPorDia(
        @Param("desde") LocalDateTime desde, 
        @Param("hasta") LocalDateTime hasta
    );
}
```

---

## Análisis de Impacto

### Antes de Índices

```sql
EXPLAIN ANALYZE 
SELECT * FROM pedidos 
WHERE cliente_id = 123 
ORDER BY fecha_creacion DESC 
LIMIT 10;

-- Resultado típico:
-- Seq Scan on pedidos  (cost=0.00..1000.00 rows=10000 width=200)
--   Filter: (cliente_id = 123)
-- Sort  (cost=500.00..550.00 rows=100 width=200)
-- Planning Time: 0.5 ms
-- Execution Time: 250.00 ms  ❌ LENTO
```

### Después de Índices

```sql
EXPLAIN ANALYZE 
SELECT * FROM pedidos 
WHERE cliente_id = 123 
ORDER BY fecha_creacion DESC 
LIMIT 10;

-- Resultado esperado:
-- Index Scan using idx_pedidos_cliente_fecha on pedidos (cost=0.50..10.00)
--   Index Cond: (cliente_id = 123)
-- Planning Time: 0.1 ms
-- Execution Time: 0.5 ms  ✅ 500x MÁS RÁPIDO
```

---

## Test de Validación

```java
@SpringBootTest
@Sql(scripts = "/sql/seed-pedidos-test.sql") // Insertar 10,000 pedidos
class PedidoRepositoryIndexTest {

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findByClienteId_DebeUsarIndice() {
        // Forzar análisis de query
        String explainQuery = """
            EXPLAIN (FORMAT JSON, ANALYZE) 
            SELECT * FROM pedidos 
            WHERE cliente_id = 1 
            ORDER BY fecha_creacion DESC 
            LIMIT 10
        """;

        String plan = (String) entityManager
            .createNativeQuery(explainQuery)
            .getSingleResult();

        // Verificar que usa índice
        assertThat(plan).containsIgnoringCase("Index Scan");
        assertThat(plan).doesNotContain("Seq Scan");
    }

    @Test
    void findByClienteId_DebeSerRapido() {
        long inicio = System.currentTimeMillis();
        
        Page<Pedido> pedidos = pedidoRepository.findByClienteIdOrderByFechaCreacionDesc(
            1, PageRequest.of(0, 10)
        );
        
        long duracion = System.currentTimeMillis() - inicio;

        // Debe completar en menos de 100ms incluso con 10,000+ pedidos
        assertThat(duracion).isLessThan(100);
        assertThat(pedidos).isNotEmpty();
    }
}
```

---

## Consideraciones de Mantenimiento

### Tamaño Estimado de Índices

| Índice | Columnas | Tamaño Estimado (100k filas) |
|--------|----------|------------------------------|
| idx_pedidos_fecha_creacion | fecha_creacion | ~2 MB |
| idx_pedidos_cliente_fecha | cliente_id, fecha_creacion | ~3 MB |
| idx_pedidos_estado_fecha | estado, fecha_creacion | ~2.5 MB |
| **Total adicional** | | **~7.5 MB** |

### Impacto en Escrituras

- **INSERT:** +5-10% de tiempo (actualización de índices)
- **UPDATE en fecha:** +10% (reindexación)
- **DELETE:** +5% (limpieza de índices)

**Trade-off aceptable:** Las lecturas son 100x más frecuentes que escrituras.

---

## Pasos de Implementación

1. [ ] Crear archivo `V3__add_performance_indexes.sql`
2. [ ] Ejecutar migración en ambiente de desarrollo
3. [ ] Verificar con `EXPLAIN ANALYZE` que los índices se usan
4. [ ] Agregar `@Index` en entities (documentación)
5. [ ] Ejecutar migración en staging
6. [ ] Medir tiempos antes/después
7. [ ] Ejecutar en producción (horario de bajo tráfico)

---

## Estimación: 1 hora

**Desglose:**
- Crear migración: 20 min
- Probar en desarrollo: 15 min
- Actualizar entities: 10 min
- Documentación: 10 min
- Buffer para problemas: 5 min

