# 🔍 ANÁLISIS EXHAUSTIVO DEL PROYECTO - ISSUES DETECTADOS

> **Fecha de análisis:** 2026-02-08  
> **Proyecto:** backend_ecommerce (Sistema Omnicanal)  
> **Versión Spring Boot:** 3.5.6  
> **Analista:** Arquitecto Senior Spring Boot

---

## 📊 RESUMEN EJECUTIVO

| Severidad | Total Issues | Estimación Total |
|-----------|-------------|------------------|
| 🔴 CRÍTICO | 8 | 16 horas |
| 🟡 ALTO | 12 | 24 horas |
| 🟢 MEDIO | 15 | 20 horas |
| **TOTAL** | **35** | **60 horas** |

---

# 🔴 ISSUES CRÍTICOS (Bloquean Producción)

---

## 🔴 CRÍTICO #001: Password y JWT Secret Hardcodeados en application.properties

**Archivo:** `src/main/resources/application.properties:30-31, 49-50`  
**Severidad:** CRÍTICA  
**Categoría:** Seguridad - Secrets Exposure

### Problema detectado:
```properties
# ❌ PELIGRO: Credenciales expuestas en código fuente
spring.datasource.username=root
spring.datasource.password=admineduardox624

# ❌ PELIGRO: JWT Secret visible en código fuente
app.jwt-secret=TWtTZWNyZXRKV1QyMDI0JEFwcCFFY29tbWVyY2UjRGV2ZWxvcG1lbnQlTG9jYWwmVGVzdGluZypTcHJpbmdAQm9vdFhZWg==
```

### Impacto:
- 🚨 Si el código se sube a GitHub, las credenciales quedan expuestas públicamente
- 🚨 Cualquier persona con acceso al código puede acceder a la base de datos
- 🚨 El JWT secret expuesto permite falsificar tokens de autenticación
- 🚨 Posible compromiso total del sistema

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/CRITICO-001-secrets-hardcoded.md`

**Estimación:** 2 horas  
**Prioridad:** 1 (INMEDIATA)  
**Breaking Change:** No

---

## 🔴 CRÍTICO #002: Email Admin Hardcodeado en Migración SQL

**Archivo:** `src/main/resources/db/migration/V2__insert_super_admin.sql:65`  
**Severidad:** CRÍTICA  
**Categoría:** Seguridad - Data Exposure

### Problema detectado:
```sql
-- ❌ Email personal expuesto en código fuente
INSERT INTO usuarios (email, password, enabled)
SELECT 'cesaradame624@gmail.com', '$2a$10$wPCwi1.Ku5lk8g5JGG2ZjO9fRM2oC8CpsnH1IQuqOSfFbX9w8.YL.', TRUE
```

### Impacto:
- Email personal expuesto en repositorio
- Hash de contraseña visible (aunque es BCrypt, no debería estar en código)
- Violación de privacidad

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/CRITICO-002-email-hardcoded.md`

**Estimación:** 1 hora  
**Prioridad:** 1 (INMEDIATA)  
**Breaking Change:** No

---

## 🔴 CRÍTICO #003: CORS Configurado Solo para localhost

**Archivo:** `src/main/java/com/.../security/SecurityConfig.java:60-61`  
**Severidad:** CRÍTICA  
**Categoría:** Seguridad - Configuración Insegura

### Problema detectado:
```java
// ❌ Solo permite localhost - NO FUNCIONARÁ EN PRODUCCIÓN
corsConfiguration.setAllowedOrigins(java.util.List.of("http://localhost:4200"));
```

### Impacto:
- El frontend en producción NO podrá comunicarse con el backend
- Si se cambia a "*" sin cuidado, se expone a ataques CSRF

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/CRITICO-003-cors-config.md`

**Estimación:** 2 horas  
**Prioridad:** 1 (INMEDIATA)  
**Breaking Change:** No

---

## 🔴 CRÍTICO #004: Falta Validación de Monto Máximo en Pedidos

**Archivo:** `src/main/java/.../service/impl/PedidoTxService.java:117-118`  
**Severidad:** CRÍTICA  
**Categoría:** Seguridad - Validación de Negocio

### Problema detectado:
```java
// ✅ Solo valida mínimo, pero...
if (total.compareTo(new BigDecimal("10.00")) < 0) {
    throw new BadRequestException("El pedido mínimo es $10.00");
}
// ❌ NO HAY VALIDACIÓN DE MONTO MÁXIMO
// Un atacante podría crear pedidos de $999,999,999.99
```

### Impacto:
- Posibles pedidos fraudulentos de montos exorbitantes
- Problemas con pasarelas de pago
- Overflow en reportes y estadísticas

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/CRITICO-004-monto-maximo.md`

**Estimación:** 1 hora  
**Prioridad:** 1 (INMEDIATA)  
**Breaking Change:** No

---

## 🔴 CRÍTICO #005: Precio Manual en POS Sin Validación de Rango

**Archivo:** `src/main/java/.../model/dto/ItemVentaDto.java:37-40`  
**Severidad:** CRÍTICA  
**Categoría:** Seguridad - Validación de Negocio

### Problema detectado:
```java
/**
 * ✅ OPCIONAL: Precio unitario manual para descuentos en POS
 * Si es null, se usa el precio actual del producto
 */
private BigDecimal precioUnitarioManual;
// ❌ SIN @DecimalMin/@DecimalMax - Un vendedor podría poner $0.01
```

### Impacto:
- Vendedores deshonestos podrían vender productos a $0.01
- Pérdidas financieras masivas
- Fraude interno

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/CRITICO-005-precio-manual-pos.md`

**Estimación:** 2 horas  
**Prioridad:** 1 (INMEDIATA)  
**Breaking Change:** Posible (si ya hay ventas con precios manuales)

---

## 🔴 CRÍTICO #006: Descuento del 100% Permitido

**Archivo:** `src/main/java/.../model/dto/CodigoDescuentoDto.java:21-22`  
**Severidad:** CRÍTICA  
**Categoría:** Seguridad - Validación de Negocio

### Problema detectado:
```java
@DecimalMax(value = "100.00", message = "El descuento no puede exceder el 100%")
private BigDecimal porcentajeDescuento;
// ❌ Permite crear códigos de descuento del 100% = PRODUCTOS GRATIS
```

### Impacto:
- Cualquier admin puede crear cupones de descuento del 100%
- Productos completamente gratis
- Pérdidas financieras

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/CRITICO-006-descuento-100.md`

**Estimación:** 1 hora  
**Prioridad:** 1 (INMEDIATA)  
**Breaking Change:** No

---

## 🔴 CRÍTICO #007: Falta Rate Limiting en Endpoints Sensibles

**Archivo:** `src/main/java/.../controller/AuthController.java`  
**Severidad:** CRÍTICA  
**Categoría:** Seguridad - DoS/Brute Force

### Problema detectado:
```java
@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody @Valid LoginRequestDto loginDto) {
    // ❌ SIN RATE LIMITING
    // Un atacante puede intentar millones de contraseñas por segundo
}

@PostMapping("/forgot-password")
public ResponseEntity<MensajeResponse> forgotPassword(@RequestParam("email") String userEmail) {
    // ❌ SIN RATE LIMITING
    // Se puede enviar spam de emails infinitos
}
```

### Impacto:
- Ataques de fuerza bruta a contraseñas
- Enumeración de usuarios
- Spam de emails
- DoS al servidor de emails

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/CRITICO-007-rate-limiting.md`

**Estimación:** 4 horas  
**Prioridad:** 1 (INMEDIATA)  
**Breaking Change:** No

---

## 🔴 CRÍTICO #008: Falta Validación de Extensiones de Archivo

**Archivo:** `src/main/java/.../service/impl/FileStorageServiceImpl.java:36-38`  
**Severidad:** CRÍTICA  
**Categoría:** Seguridad - File Upload

### Problema detectado:
```java
String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
// ❌ Solo limpia el path pero NO valida la extensión
// Un atacante podría subir: malware.exe.jpg o evil.php.png
```

### Impacto:
- Posible ejecución de código malicioso
- Path traversal attacks
- Compromiso del servidor

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/CRITICO-008-file-validation.md`

**Estimación:** 3 horas  
**Prioridad:** 1 (INMEDIATA)  
**Breaking Change:** No

---

# 🟡 ISSUES DE SEVERIDAD ALTA (Impactan Funcionamiento)

---

## 🟡 ALTO #001: Falta @Transactional en Múltiples Métodos de Servicio

**Archivos:** Varios servicios  
**Severidad:** ALTA  
**Categoría:** Consistencia de Datos

### Problema detectado:
```java
// UsuarioServiceImpl.java - El mapToDto no tiene transactional definido
// Algunos métodos no tienen readOnly = true para optimización
```

### Impacto:
- Posibles inconsistencias de datos
- Problemas de lazy loading
- Performance subóptima en lecturas

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-001-transactional.md`

**Estimación:** 2 horas  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #002: Queries N+1 en Listados

**Archivo:** `src/main/java/.../service/impl/ClienteServiceImpl.java`  
**Severidad:** ALTA  
**Categoría:** Performance

### Problema detectado:
```java
// Specification sin JOIN FETCH - causa N+1 queries
Specification<Cliente> spec = (root, query, cb) -> {
    var usuarioJoin = root.join("usuario", jakarta.persistence.criteria.JoinType.LEFT);
    // Al iterar sobre los resultados, cada acceso a usuario/pedidos genera queries adicionales
}
```

### Impacto:
- Con 100 clientes = 101 queries en vez de 1
- Latencia extrema en listados
- Sobrecarga de la base de datos

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-002-n-plus-one.md`

**Estimación:** 3 horas  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #003: Falta Manejo de ResourceConflictException en GlobalExceptionHandler

**Archivo:** `src/main/java/.../exception/GlobalExceptionHandler.java`  
**Severidad:** ALTA  
**Categoría:** Manejo de Errores

### Problema detectado:
```java
// ❌ NO HAY HANDLER PARA ResourceConflictException
// Esta excepción se usa en múltiples lugares del código
@ExceptionHandler(ResourceConflictException.class) // FALTA
```

### Impacto:
- Errores de concurrencia devuelven 500 en vez de 409
- Frontend no puede manejar conflictos apropiadamente
- Mala experiencia de usuario

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-003-exception-handler.md`

**Estimación:** 1 hora  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #004: Logging Insuficiente en Operaciones Críticas

**Archivo:** `src/main/java/.../service/impl/PagoServiceImpl.java` (implícito)  
**Severidad:** ALTA  
**Categoría:** Observabilidad

### Problema detectado:
```java
// No se registran intentos de pago, montos, tiempos de respuesta
// En caso de disputa con cliente, no hay trazabilidad
```

### Impacto:
- Imposible auditar operaciones financieras
- Difícil depurar problemas de pago
- Riesgo legal en disputas

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-004-logging-pagos.md`

**Estimación:** 2 horas  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #005: Falta Validación de Stock Negativo

**Archivo:** `src/main/java/.../model/dto/ProductoDto.java`  
**Severidad:** ALTA  
**Categoría:** Validación de Negocio

### Problema detectado:
```java
// ProductoDto no tiene @Min(0) en stock
// Se podría crear/actualizar productos con stock -100
private Integer stock;
```

### Impacto:
- Stock negativo en productos
- Reportes de inventario incorrectos
- Posibles problemas en pedidos

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-005-stock-negativo.md`

**Estimación:** 1 hora  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #006: Falta Índice en Tabla pedidos por fecha_creacion

**Archivo:** `src/main/resources/db/migration/V1__init_database_schema.sql` (implícito)  
**Severidad:** ALTA  
**Categoría:** Performance

### Problema detectado:
```java
// PedidoRepository tiene múltiples queries por fecha
@Query("... ORDER BY p.fechaCreacion DESC")
// Pero la entidad no define índice para este campo
```

### Impacto:
- Queries lentas en listados de pedidos
- Full table scans
- Degradación con volumen de datos

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-006-indice-pedidos.md`

**Estimación:** 1 hora  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #007: Password Sin Validación de Complejidad

**Archivo:** `src/main/java/.../model/dto/RegisterRequestDto.java:28-29`  
**Severidad:** ALTA  
**Categoría:** Seguridad

### Problema detectado:
```java
@NotBlank(message = "La contraseña es requerida")
@Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
private String password;
// ❌ Permite contraseñas débiles como "123456" o "aaaaaa"
```

### Impacto:
- Usuarios con contraseñas débiles
- Fácil de atacar por fuerza bruta
- Compromiso de cuentas

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-007-password-strength.md`

**Estimación:** 2 horas  
**Prioridad:** 2  
**Breaking Change:** Sí (registro de nuevos usuarios)

---

## 🟡 ALTO #008: Falta Paginación en Endpoint /categorias/all

**Archivo:** `src/main/java/.../controller/CategoriaController.java:34-37`  
**Severidad:** ALTA  
**Categoría:** Performance

### Problema detectado:
```java
@GetMapping("/categorias/all")
public ResponseEntity<List<CategoriaDto>> showAllList() {
    List<CategoriaDto> categorias = categoriaService.listAll();
    // ❌ SIN PAGINACIÓN - Si hay 10,000 categorías, devuelve todas
    return ResponseEntity.ok(categorias);
}
```

### Impacto:
- Memory out of bounds con muchas categorías
- Respuestas lentas
- Posible DoS

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-008-paginacion-categorias.md`

**Estimación:** 1 hora  
**Prioridad:** 2  
**Breaking Change:** Sí (cambio de estructura de respuesta)

---

## 🟡 ALTO #009: CompletableFuture.runAsync Sin Executor Definido

**Archivo:** `src/main/java/.../service/impl/PedidoServiceImpl.java:379-389`  
**Severidad:** ALTA  
**Categoría:** Resource Management

### Problema detectado:
```java
CompletableFuture.runAsync(() -> {
    try {
        emailService.sendOrderStatusUpdateEmail(...);
    } catch (Exception e) {
        log.error("Error enviando email de actualización", e);
    }
});
// ❌ Sin Executor definido - Usa ForkJoinPool.commonPool()
// Puede causar thread starvation
```

### Impacto:
- Thread starvation
- Tareas bloqueadas
- Difícil de diagnosticar

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-009-executor-async.md`

**Estimación:** 2 horas  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #010: Falta Timeout en Operaciones Externas

**Archivo:** `src/main/java/.../service/impl/EmailServiceImpl.java` (implícito)  
**Severidad:** ALTA  
**Categoría:** Resiliencia

### Problema detectado:
```properties
# application.properties
spring.mail.host=
# ❌ SIN CONFIGURACIÓN DE TIMEOUT
# Si el servidor de email está lento, el request se queda colgado
```

### Impacto:
- Requests colgados indefinidamente
- Conexiones ocupadas
- Degradación del servicio

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-010-mail-timeout.md`

**Estimación:** 1 hora  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #011: Falta Validación de Teléfono Opcional

**Archivo:** `src/main/java/.../model/dto/RegisterRequestDto.java:21`  
**Severidad:** ALTA  
**Categoría:** Validación

### Problema detectado:
```java
@Pattern(regexp = "^[0-9]{10,20}$", message = "...", groups = {})
private String telefono;
// ❌ @Pattern sin @NotBlank permite string vacío
// El regex no valida "" pero sí falla con "abc"
// groups = {} no tiene sentido
```

### Impacto:
- Validación inconsistente
- Datos de teléfono incorrectos

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-011-telefono-validacion.md`

**Estimación:** 1 hora  
**Prioridad:** 2  
**Breaking Change:** No

---

## 🟡 ALTO #012: Falta Auditoría de Cambios de Estado de Pedidos

**Archivo:** `src/main/java/.../service/impl/PedidoServiceImpl.java:367`  
**Severidad:** ALTA  
**Categoría:** Trazabilidad

### Problema detectado:
```java
// TODO: Implementar auditoría aquí
log.info("Estado de pedido {} cambiado de {} a {}", id, estadoAnterior, nuevoEstado);
// ❌ Solo logging, no hay tabla de auditoría persistente
```

### Impacto:
- No hay historial persistente de cambios
- Imposible ver quién cambió qué y cuándo
- Problemas de compliance

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/ALTO-012-auditoria-pedidos.md`

**Estimación:** 4 horas  
**Prioridad:** 2  
**Breaking Change:** No (nuevo feature)

---

# 🟢 ISSUES DE SEVERIDAD MEDIA (Mejoras Importantes)

---

## 🟢 MEDIO #001: @CrossOrigin Duplicado en AuthController

**Archivo:** `src/main/java/.../controller/AuthController.java:34`  
**Severidad:** MEDIA  
**Categoría:** Código Duplicado

### Problema detectado:
```java
@CrossOrigin(origins = {"http://192.168.1.129:4200", "http://localhost:4200"})
public class AuthController {
// ❌ CORS ya está configurado globalmente en SecurityConfig
// Esta anotación es redundante y podría causar conflictos
}
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-001-crossorigin-duplicado.md`

**Estimación:** 0.5 horas  
**Prioridad:** 3

---

## 🟢 MEDIO #002: Código Duplicado en obtenerClienteIdDesdeAuth

**Archivos:** `CarritoController.java`, `ReseniaController.java`  
**Severidad:** MEDIA  
**Categoría:** Código Duplicado

### Problema detectado:
```java
// Mismo código en 2 controladores
private Integer obtenerClienteIdDesdeAuth(Authentication authentication) {
    String email = authentication.getName();
    Cliente cliente = clienteRepository.findByUsuario_Email(email)
            .orElseThrow(() -> new ResourceNotFoundException("No se encontró un perfil..."));
    return cliente.getId();
}
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-002-codigo-duplicado-cliente.md`

**Estimación:** 1 hora  
**Prioridad:** 3

---

## 🟢 MEDIO #003: Magic Number en MAX_ITEMS_DISTINTOS

**Archivo:** `src/main/java/.../service/impl/CarritoServiceImpl.java:34-35`  
**Severidad:** MEDIA  
**Categoría:** Mantenibilidad

### Problema detectado:
```java
private static final int MAX_ITEMS_DISTINTOS = 50;
private static final int MAX_CANTIDAD_POR_ITEM = 100;
// ❌ Debería estar en application.properties para cambiar sin recompilar
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-003-magic-numbers.md`

**Estimación:** 1 hora  
**Prioridad:** 3

---

## 🟢 MEDIO #004: Uso de System.out.println en FileStorageService

**Archivo:** `src/main/java/.../service/impl/FileStorageServiceImpl.java:66`  
**Severidad:** MEDIA  
**Categoría:** Logging

### Problema detectado:
```java
System.err.println("Error al eliminar archivo: " + fileUrl + " - " + e.getMessage());
// ❌ Debería usar SLF4J Logger
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-004-system-out.md`

**Estimación:** 0.5 horas  
**Prioridad:** 3

---

## 🟢 MEDIO #005: Falta Documentación Swagger en Controllers

**Archivos:** Todos los controllers  
**Severidad:** MEDIA  
**Categoría:** Documentación

### Problema detectado:
```java
// springdoc está incluido en pom.xml pero no hay anotaciones @Operation
@GetMapping
public ResponseEntity<MensajeResponse> showAll(...) {
    // Sin @Operation, @ApiResponse, @Parameter
}
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-005-swagger-docs.md`

**Estimación:** 4 horas  
**Prioridad:** 3

---

## 🟢 MEDIO #006: Tests Unitarios Mínimos

**Archivo:** `src/test/java/.../PrimerapiApplicationTests.java`  
**Severidad:** MEDIA  
**Categoría:** Testing

### Problema detectado:
```java
// Solo existe el test de contexto por defecto
// No hay tests para:
// - Controllers
// - Services
// - Repositories
// - Seguridad
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-006-tests.md`

**Estimación:** 8+ horas (ongoing)  
**Prioridad:** 3

---

## 🟢 MEDIO #007: Falta Healthcheck Endpoint

**Archivo:** N/A  
**Severidad:** MEDIA  
**Categoría:** Observabilidad

### Problema detectado:
- No hay Spring Boot Actuator configurado
- No hay endpoint /health para monitoreo
- No hay métricas expuestas

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-007-actuator.md`

**Estimación:** 1 hora  
**Prioridad:** 3

---

## 🟢 MEDIO #008: Falta Compresión de Respuestas

**Archivo:** `src/main/resources/application.properties`  
**Severidad:** MEDIA  
**Categoría:** Performance

### Problema detectado:
```properties
# No hay configuración de compresión
# Respuestas JSON grandes van sin comprimir
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-008-compression.md`

**Estimación:** 0.5 horas  
**Prioridad:** 3

---

## 🟢 MEDIO #009: Builder Pattern Inconsistente

**Archivos:** Varios DTOs  
**Severidad:** MEDIA  
**Categoría:** Consistencia de Código

### Problema detectado:
```java
// Algunos DTOs tienen @Builder, otros no
// RegisterRequestDto: @Builder ✓
// ClienteUpdateDto: Sin verificar
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-009-builder-pattern.md`

**Estimación:** 2 horas  
**Prioridad:** 3

---

## 🟢 MEDIO #010: Enum OrderChannel Podría Extenderse

**Archivo:** `src/main/java/.../model/entity/OrderChannel.java`  
**Severidad:** MEDIA  
**Categoría:** Extensibilidad

### Problema detectado:
```java
public enum OrderChannel {
    ONLINE,
    POS
    // ❓ ¿Qué pasa si se agrega APP_MOVIL, MARKETPLACE, etc.?
    // No hay campos de metadata
}
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-010-order-channel.md`

**Estimación:** 1 hora  
**Prioridad:** 3

---

## 🟢 MEDIO #011: Fecha Fija para Password Reset URL

**Archivo:** `src/main/java/.../service/impl/UsuarioServiceImpl.java:173`  
**Severidad:** MEDIA  
**Categoría:** Configuración Hardcoded

### Problema detectado:
```java
String resetUrl = "http://localhost:3000/reset-password?token=" + myToken.getToken();
// ❌ URL hardcoded - no funcionará en producción
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-011-reset-url.md`

**Estimación:** 0.5 horas  
**Prioridad:** 3

---

## 🟢 MEDIO #012: Exception Genérica Catch en Controllers

**Archivos:** Varios controllers  
**Severidad:** MEDIA  
**Categoría:** Manejo de Errores

### Problema detectado:
```java
} catch (Exception ex) {
    throw new BadRequestException("Error al crear usuario administrador: " + ex.getMessage());
}
// ❌ Catch demasiado amplio - oculta errores específicos
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-012-exception-handling.md`

**Estimación:** 2 horas  
**Prioridad:** 3

---

## 🟢 MEDIO #013: Falta Versionamiento de API

**Archivos:** Todos los controllers  
**Severidad:** MEDIA  
**Categoría:** API Design

### Problema detectado:
```java
@RequestMapping("/api/v1/...")
// ✓ Bien: Usa v1
// ❌ Pero no hay estrategia de deprecación ni v2
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-013-api-versioning.md`

**Estimación:** 1 hora  
**Prioridad:** 3

---

## 🟢 MEDIO #014: Falta Cache en Productos Destacados/Más Vendidos

**Archivo:** `src/main/java/.../service/impl/DashboardServiceImpl.java`  
**Severidad:** MEDIA  
**Categoría:** Performance

### Problema detectado:
```java
// Queries pesadas que se ejecutan en cada request
@GetMapping("/top-products")
public ResponseEntity<List<TopProductDto>> getTopProducts() {
    return ResponseEntity.ok(dashboardService.getTopSellingProducts());
    // ❌ Sin @Cacheable - se recalcula cada vez
}
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-014-cache-dashboard.md`

**Estimación:** 1 hora  
**Prioridad:** 3

---

## 🟢 MEDIO #015: Lombok @Data en Entidades JPA

**Archivos:** Todas las entidades  
**Severidad:** MEDIA  
**Categoría:** Best Practices

### Problema detectado:
```java
@Data // ❌ Genera equals/hashCode problemáticos para JPA
@Entity
public class Producto implements Serializable {
    // Con @Data, equals() usa TODOS los campos
    // Esto rompe lazy loading y puede causar StackOverflow
}
```

### Solución propuesta:
Ver archivo: `/docs/refactoring/solutions/MEDIO-015-lombok-data.md`

**Estimación:** 2 horas  
**Prioridad:** 3

---

# 📝 NOTAS ADICIONALES

## Dependencias de Seguridad Recomendadas

```xml
<!-- pom.xml - Agregar para mejorar seguridad -->
<dependency>
    <groupId>org.owasp</groupId>
    <artifactId>dependency-check-maven</artifactId>
    <version>8.4.0</version>
    <scope>test</scope>
</dependency>
```

## Configuración de Producción Recomendada

- Usar perfiles de Spring (application-prod.properties)
- Habilitar HTTPS obligatorio
- Configurar connection pooling (HikariCP ya incluido)
- Rate limiting con Bucket4j o Redis

---

**Última actualización:** 2026-02-08  
**Próxima revisión:** Después de Sprint 1

