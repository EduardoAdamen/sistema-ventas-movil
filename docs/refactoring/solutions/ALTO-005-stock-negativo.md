# 🟡 ALTO #005: Falta Validación de Stock Negativo

## Problema
```java
// ProductoDto.java - Sin validación @Min(0)
private Integer stock;
// Se podría crear/actualizar productos con stock = -100
```

## Impacto
- Inventario con valores negativos
- Reportes de stock incorrectos
- Posibles ventas de productos "fantasma"

---

## Solución Completa

### 1. Agregar Validación en DTOs

```java
// ProductoDto.java
package com.eduardo.ecommerce.model.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class ProductoDto {

    private Integer id;

    @NotBlank(message = "El nombre es requerido")
    @Size(min = 2, max = 200, message = "El nombre debe tener entre 2 y 200 caracteres")
    private String nombre;

    @Size(max = 2000, message = "La descripción no puede exceder 2000 caracteres")
    private String descripcion;

    @NotNull(message = "El precio es requerido")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor a $0.00")
    @DecimalMax(value = "999999.99", message = "El precio no puede exceder $999,999.99")
    private BigDecimal precio;

    // ✅ NUEVA VALIDACIÓN
    @NotNull(message = "El stock es requerido")
    @Min(value = 0, message = "El stock no puede ser negativo")
    @Max(value = 999999, message = "El stock no puede exceder 999,999 unidades")
    private Integer stock;

    @NotNull(message = "La categoría es requerida")
    private Integer categoriaId;

    private String imagenUrl;

    private Boolean activo = true;

    // Getters y Setters...
}
```

### 2. Agregar Validación en Entity (Doble Protección)

```java
// Producto.java
package com.eduardo.ecommerce.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(nullable = false, precision = 10, scale = 2)
    @DecimalMin(value = "0.01", message = "El precio debe ser positivo")
    private BigDecimal precio;

    // ✅ VALIDACIÓN A NIVEL DE ENTITY
    @Column(nullable = false)
    @Min(value = 0, message = "El stock no puede ser negativo")
    @ColumnDefault("0")
    private Integer stock;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(name = "imagen_url")
    private String imagenUrl;

    @Column(nullable = false)
    private Boolean activo = true;

    // ✅ Método helper para decrementar stock de forma segura
    public void decrementarStock(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser positiva");
        }
        if (this.stock < cantidad) {
            throw new IllegalStateException("Stock insuficiente. Disponible: " + this.stock);
        }
        this.stock -= cantidad;
    }

    // ✅ Método helper para incrementar stock de forma segura
    public void incrementarStock(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser positiva");
        }
        this.stock += cantidad;
    }

    // Getters y Setters...
}
```

### 3. Validación en el Servicio

```java
// ProductoServiceImpl.java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductoServiceImpl implements ProductoService {

    private final ProductoRepository productoRepository;

    @Override
    @Transactional
    public ProductoDto create(ProductoDto dto) {
        // ✅ Validación explícita adicional
        validarStock(dto.getStock());
        
        Producto producto = mapToEntity(dto);
        return mapToDto(productoRepository.save(producto));
    }

    @Override
    @Transactional
    public ProductoDto update(Integer id, ProductoDto dto) {
        Producto producto = productoRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
        
        // ✅ Validación explícita adicional
        validarStock(dto.getStock());
        
        updateFields(producto, dto);
        return mapToDto(productoRepository.save(producto));
    }

    @Override
    @Transactional
    public void actualizarStock(Integer productoId, int cantidad) {
        Producto producto = productoRepository.findById(productoId)
            .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
        
        int nuevoStock = producto.getStock() + cantidad;
        
        if (nuevoStock < 0) {
            throw new BadRequestException(
                String.format("El stock resultante (%d) no puede ser negativo. " +
                    "Stock actual: %d, cantidad a modificar: %d",
                    nuevoStock, producto.getStock(), cantidad)
            );
        }
        
        producto.setStock(nuevoStock);
        productoRepository.save(producto);
    }

    private void validarStock(Integer stock) {
        if (stock == null) {
            throw new BadRequestException("El stock es requerido");
        }
        if (stock < 0) {
            throw new BadRequestException("El stock no puede ser negativo: " + stock);
        }
        if (stock > 999999) {
            throw new BadRequestException("El stock no puede exceder 999,999 unidades");
        }
    }
}
```

### 4. Agregar Constraint a Nivel de Base de Datos

```sql
-- V3__add_stock_constraint.sql
-- Migración para agregar restricción CHECK

-- Primero, corregir datos existentes (si los hay)
UPDATE productos SET stock = 0 WHERE stock < 0;

-- Agregar constraint
ALTER TABLE productos 
ADD CONSTRAINT chk_stock_non_negative CHECK (stock >= 0);

-- Agregar constraint para precio también (si no existe)
ALTER TABLE productos 
ADD CONSTRAINT chk_precio_positive CHECK (precio > 0);
```

---

## Test de Validación

```java
@SpringBootTest
@Transactional
class ProductoStockValidationTest {

    @Autowired
    private ProductoService productoService;

    @Autowired
    private ProductoRepository productoRepository;

    @Test
    void create_DebeRechazar_StockNegativo() {
        ProductoDto dto = ProductoDto.builder()
            .nombre("Test Product")
            .precio(new BigDecimal("10.00"))
            .stock(-5) // ❌ Stock negativo
            .categoriaId(1)
            .build();

        assertThrows(BadRequestException.class, () -> {
            productoService.create(dto);
        });
    }

    @Test
    void create_DebeAceptar_StockCero() {
        ProductoDto dto = ProductoDto.builder()
            .nombre("Test Product")
            .precio(new BigDecimal("10.00"))
            .stock(0) // ✅ Stock cero es válido
            .categoriaId(1)
            .build();

        ProductoDto created = productoService.create(dto);
        
        assertEquals(0, created.getStock());
    }

    @Test
    void actualizarStock_DebeRechazar_ResultadoNegativo() {
        // Arrange: Producto con stock = 5
        Integer productoId = crearProductoConStock(5);

        // Act & Assert: Intentar decrementar 10 (resultado sería -5)
        assertThrows(BadRequestException.class, () -> {
            productoService.actualizarStock(productoId, -10);
        });

        // Verificar que el stock no cambió
        Producto producto = productoRepository.findById(productoId).get();
        assertEquals(5, producto.getStock());
    }

    @Test
    void decrementarStock_DebeSerTransaccional() {
        // Arrange
        Integer productoId = crearProductoConStock(10);

        // Act: Decrementar stock correctamente
        productoService.actualizarStock(productoId, -3);

        // Assert
        Producto producto = productoRepository.findById(productoId).get();
        assertEquals(7, producto.getStock());
    }

    @Test
    void entityMethod_DebePrevenirStockNegativo() {
        Producto producto = new Producto();
        producto.setStock(5);

        // ✅ Debe funcionar
        producto.decrementarStock(3);
        assertEquals(2, producto.getStock());

        // ❌ Debe fallar
        assertThrows(IllegalStateException.class, () -> {
            producto.decrementarStock(10);
        });
    }

    private Integer crearProductoConStock(int stock) {
        // Crear producto de prueba...
        return 1;
    }
}
```

---

## Casos Edge a Considerar

| Escenario | Comportamiento Esperado |
|-----------|------------------------|
| stock = -1 | ❌ Rechazar |
| stock = 0 | ✅ Aceptar |
| stock = 1 | ✅ Aceptar |
| stock = 999999 | ✅ Aceptar |
| stock = 1000000 | ❌ Rechazar (muy alto) |
| stock = null | ❌ Rechazar |
| Decrementar más de lo disponible | ❌ Rechazar |
| Decrementar exactamente lo disponible | ✅ Aceptar (stock queda en 0) |

---

## Pasos de Implementación

1. [ ] Agregar `@Min(0)` y `@Max` en ProductoDto
2. [ ] Agregar validación en entity Producto
3. [ ] Agregar métodos helper `decrementarStock()` e `incrementarStock()`
4. [ ] Modificar ProductoServiceImpl con validaciones
5. [ ] Crear migración SQL con CHECK constraint
6. [ ] Crear tests unitarios
7. [ ] Verificar datos existentes en BD

---

## Estimación: 1 hora

**Desglose:**
- Modificar DTO y Entity: 15 min
- Modificar Service: 15 min
- Crear migración SQL: 10 min
- Tests: 15 min
- Code review: 5 min

