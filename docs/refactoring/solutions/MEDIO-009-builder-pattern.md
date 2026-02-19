# 🟢 MEDIO #009: Builder Pattern Inconsistente

## Problema
```java
// Algunos DTOs tienen @Builder, otros no
// RegisterRequestDto: @Builder ✓
// ClienteUpdateDto: Sin @Builder
// ProductoDto: Sin verificar
```

## Impacto
- Inconsistencia en la creación de objetos
- Código de tests más verboso
- Dificultad al crear objetos complejos

---

## Solución

### Estandarizar DTOs con Lombok

```java
// Patrón estándar para TODOS los DTOs
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExampleDto {
    private Integer id;
    private String nombre;
    // ...campos
}
```

### Lista de DTOs a Actualizar

| DTO | Tiene @Builder | Acción |
|-----|----------------|--------|
| RegisterRequestDto | ✅ | Mantener |
| LoginRequestDto | ❓ | Verificar/Agregar |
| ProductoDto | ❓ | Verificar/Agregar |
| CategoriaDto | ❓ | Verificar/Agregar |
| PedidoDto | ❓ | Verificar/Agregar |
| ClienteDto | ❓ | Verificar/Agregar |
| ClienteUpdateDto | ❓ | Verificar/Agregar |
| CarritoDto | ❓ | Verificar/Agregar |

### Ejemplo de Uso del Builder

```java
// ✅ Con @Builder - código limpio
ProductoDto producto = ProductoDto.builder()
    .nombre("Laptop")
    .precio(new BigDecimal("999.99"))
    .stock(10)
    .categoriaId(1)
    .activo(true)
    .build();

// ❌ Sin @Builder - código verboso
ProductoDto producto = new ProductoDto();
producto.setNombre("Laptop");
producto.setPrecio(new BigDecimal("999.99"));
producto.setStock(10);
producto.setCategoriaId(1);
producto.setActivo(true);
```

---

## Script de Búsqueda

```bash
# Buscar DTOs sin @Builder
grep -L "@Builder" src/main/java/com/eduardo/ecommerce/model/dto/*.java
```

---

## Pasos de Implementación

1. [ ] Listar todos los DTOs
2. [ ] Verificar cuáles tienen @Builder
3. [ ] Agregar @Builder, @NoArgsConstructor, @AllArgsConstructor a los faltantes
4. [ ] Verificar que no rompe serialización/deserialización
5. [ ] Actualizar tests para usar builder

---

## Estimación: 0.5 horas

