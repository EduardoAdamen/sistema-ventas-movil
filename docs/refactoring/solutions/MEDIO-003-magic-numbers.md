# 🟢 MEDIO #003: Magic Numbers en Configuración

## Problema
```java
// CarritoServiceImpl.java
private static final int MAX_ITEMS_DISTINTOS = 50;
private static final int MAX_CANTIDAD_POR_ITEM = 100;
// ❌ Hardcoded - requiere recompilar para cambiar
```

## Impacto
- No se pueden cambiar límites sin recompilar
- Difícil de ajustar por entorno (dev vs prod)
- Valores dispersos en el código

---

## Solución Completa

### 1. Crear Clase de Configuración

```java
// BusinessLimitsConfig.java
package com.eduardo.ecommerce.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

@Data
@Configuration
@ConfigurationProperties(prefix = "app.limits")
@Validated
public class BusinessLimitsConfig {

    // ==========================================
    // CARRITO
    // ==========================================
    
    @Min(1) @Max(200)
    private int carritoMaxItems = 50;
    
    @Min(1) @Max(1000)
    private int carritoMaxCantidadPorItem = 100;

    // ==========================================
    // PEDIDOS
    // ==========================================
    
    @Min(1)
    private double pedidoMontoMinimo = 10.00;
    
    @Min(100)
    private double pedidoMontoMaximo = 50000.00;

    // ==========================================
    // DESCUENTOS
    // ==========================================
    
    @Min(1) @Max(100)
    private int descuentoMaximoPorcentaje = 50;

    // ==========================================
    // PRODUCTOS
    // ==========================================
    
    @Min(1)
    private int productoStockMaximo = 999999;

    // ==========================================
    // PAGINACIÓN
    // ==========================================
    
    @Min(1) @Max(100)
    private int paginacionDefaultSize = 20;
    
    @Min(10) @Max(500)
    private int paginacionMaxSize = 100;

    // ==========================================
    // ARCHIVOS
    // ==========================================
    
    @Min(1)
    private long archivoMaxSizeBytes = 5 * 1024 * 1024; // 5MB
    
    private String archivoExtensionesPermitidas = "jpg,jpeg,png,gif,webp";

    // ==========================================
    // RATE LIMITING
    // ==========================================
    
    @Min(1)
    private int rateLimitLoginPorMinuto = 5;
    
    @Min(1)
    private int rateLimitPasswordResetPorHora = 3;
}
```

### 2. Agregar Propiedades en application.properties

```properties
# ==========================================
# LÍMITES DE NEGOCIO CONFIGURABLES
# ==========================================

# Carrito
app.limits.carrito-max-items=50
app.limits.carrito-max-cantidad-por-item=100

# Pedidos
app.limits.pedido-monto-minimo=10.00
app.limits.pedido-monto-maximo=50000.00

# Descuentos
app.limits.descuento-maximo-porcentaje=50

# Productos
app.limits.producto-stock-maximo=999999

# Paginación
app.limits.paginacion-default-size=20
app.limits.paginacion-max-size=100

# Archivos
app.limits.archivo-max-size-bytes=5242880
app.limits.archivo-extensiones-permitidas=jpg,jpeg,png,gif,webp

# Rate Limiting
app.limits.rate-limit-login-por-minuto=5
app.limits.rate-limit-password-reset-por-hora=3
```

### 3. Refactorizar CarritoServiceImpl

```java
// CarritoServiceImpl.java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CarritoServiceImpl implements CarritoService {

    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;
    private final BusinessLimitsConfig limits; // ✅ Inyectar configuración

    @Override
    @Transactional
    public CarritoDto agregarItem(Integer clienteId, Integer productoId, Integer cantidad) {
        Carrito carrito = carritoRepository.findByClienteId(clienteId)
            .orElseGet(() -> crearCarritoVacio(clienteId));

        // ✅ Usar configuración en vez de constantes
        if (carrito.getItems().size() >= limits.getCarritoMaxItems()) {
            throw new BadRequestException(
                String.format("El carrito no puede tener más de %d productos diferentes",
                    limits.getCarritoMaxItems())
            );
        }

        if (cantidad > limits.getCarritoMaxCantidadPorItem()) {
            throw new BadRequestException(
                String.format("La cantidad máxima por producto es %d",
                    limits.getCarritoMaxCantidadPorItem())
            );
        }

        // ...resto del código
    }
}
```

### 4. Refactorizar PedidoTxService

```java
// PedidoTxService.java
@Service
@RequiredArgsConstructor
public class PedidoTxService {

    private final BusinessLimitsConfig limits;

    private void validarMontos(BigDecimal total) {
        BigDecimal minimo = BigDecimal.valueOf(limits.getPedidoMontoMinimo());
        BigDecimal maximo = BigDecimal.valueOf(limits.getPedidoMontoMaximo());

        if (total.compareTo(minimo) < 0) {
            throw new BadRequestException(
                String.format("El pedido mínimo es $%.2f", limits.getPedidoMontoMinimo())
            );
        }

        if (total.compareTo(maximo) > 0) {
            throw new BadRequestException(
                String.format("El pedido máximo es $%.2f", limits.getPedidoMontoMaximo())
            );
        }
    }
}
```

### 5. Uso en Controllers para Paginación

```java
// ProductoController.java
@RestController
@RequestMapping("/api/v1/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;
    private final BusinessLimitsConfig limits;

    @GetMapping
    public ResponseEntity<Page<ProductoDto>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size) {
        
        // ✅ Usar configuración para tamaño de página
        int pageSize = (size != null) 
            ? Math.min(size, limits.getPaginacionMaxSize())
            : limits.getPaginacionDefaultSize();

        Pageable pageable = PageRequest.of(page, pageSize);
        return ResponseEntity.ok(productoService.findAll(pageable));
    }
}
```

---

## Test de Validación

```java
@SpringBootTest
class BusinessLimitsConfigTest {

    @Autowired
    private BusinessLimitsConfig limits;

    @Test
    void shouldLoadDefaultValues() {
        assertThat(limits.getCarritoMaxItems()).isEqualTo(50);
        assertThat(limits.getPedidoMontoMinimo()).isEqualTo(10.00);
        assertThat(limits.getDescuentoMaximoPorcentaje()).isEqualTo(50);
    }

    @Test
    @TestPropertySource(properties = {
        "app.limits.carrito-max-items=100"
    })
    void shouldOverrideFromProperties() {
        assertThat(limits.getCarritoMaxItems()).isEqualTo(100);
    }
}
```

---

## Pasos de Implementación

1. [ ] Crear BusinessLimitsConfig.java
2. [ ] Agregar propiedades en application.properties
3. [ ] Refactorizar CarritoServiceImpl
4. [ ] Refactorizar PedidoTxService
5. [ ] Refactorizar Controllers con paginación
6. [ ] Buscar otros magic numbers en el código
7. [ ] Tests

---

## Búsqueda de Magic Numbers

```bash
# Buscar constantes numéricas sospechosas
grep -rn "private static final int" src/main/java/
grep -rn "private static final long" src/main/java/
grep -rn "new BigDecimal(\"[0-9]" src/main/java/
```

---

## Estimación: 1 hora

