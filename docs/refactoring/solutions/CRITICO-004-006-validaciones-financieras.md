# 🔴 CRÍTICO #004-006: Validaciones Financieras

## Problema
- No hay monto máximo en pedidos
- Precio manual POS sin límites
- Descuento del 100% permitido

## Solución

### 1. PedidoTxService.java - Agregar validación de monto máximo
```java
// Después de calcular el total:
BigDecimal MONTO_MAXIMO = new BigDecimal("50000.00");
BigDecimal MONTO_MINIMO = new BigDecimal("10.00");

if (total.compareTo(MONTO_MINIMO) < 0) {
    throw new BadRequestException("El pedido mínimo es $10.00");
}

if (total.compareTo(MONTO_MAXIMO) > 0) {
    throw new BadRequestException("El pedido máximo es $50,000.00. Contacte a ventas para pedidos mayoristas.");
}
```

### 2. ItemVentaDto.java - Validar precio manual
```java
@Data
@Builder
public class ItemVentaDto implements Serializable {

    @NotNull(message = "El ID del producto es obligatorio")
    private Integer productoId;

    @NotNull(message = "La cantidad es obligatoria")
    @Positive(message = "La cantidad debe ser mayor a 0")
    @Max(value = 1000, message = "La cantidad máxima en POS es 1000 unidades")
    private Integer cantidad;

    /**
     * Precio unitario manual para descuentos en POS
     * DEBE estar entre 1% y 100% del precio original
     */
    @DecimalMin(value = "0.01", message = "El precio mínimo es $0.01")
    @DecimalMax(value = "999999.99", message = "El precio máximo es $999,999.99")
    private BigDecimal precioUnitarioManual;

    @Size(max = 500, message = "La nota no puede exceder 500 caracteres")
    private String notaVendedor;
}
```

### 3. PedidoServiceImpl.java - Validar precio manual en context
```java
// En registrarVentaPos, después de obtener el producto:
if (itemDto.getPrecioUnitarioManual() != null) {
    BigDecimal precioOriginal = producto.getPrecio();
    BigDecimal precioManual = itemDto.getPrecioUnitarioManual();
    
    // No permitir precio mayor al original (no hay sobrecargo)
    if (precioManual.compareTo(precioOriginal) > 0) {
        throw new BadRequestException("El precio manual no puede ser mayor al precio del producto");
    }
    
    // No permitir descuento mayor al 50%
    BigDecimal minimoPermitido = precioOriginal.multiply(new BigDecimal("0.50"));
    if (precioManual.compareTo(minimoPermitido) < 0) {
        throw new BadRequestException("El descuento máximo permitido es 50%");
    }
    
    precioUnitario = precioManual;
} else {
    precioUnitario = producto.getPrecio();
}
```

### 4. CodigoDescuentoDto.java - Limitar descuento máximo
```java
@NotNull(message = "El porcentaje de descuento es requerido")
@DecimalMin(value = "0.01", message = "El descuento debe ser mayor a 0")
@DecimalMax(value = "50.00", message = "El descuento máximo permitido es 50%")
private BigDecimal porcentajeDescuento;
```

### 5. application.properties - Externalizar límites
```properties
# Límites de negocio
business.order.min-amount=10.00
business.order.max-amount=50000.00
business.discount.max-percentage=50.00
business.pos.max-discount-percentage=50.00
```

## Test de Validación
```java
@Test
void crearPedido_DeberiaRechazar_MontoMuyAlto() {
    // Crear pedido con total > $50,000
    assertThrows(BadRequestException.class, () -> {
        pedidoService.crearPedido(auth, pedidoConMontoExcesivo);
    });
}

@Test
void codigoDescuento_DeberiaRechazar_MayorA50() {
    CodigoDescuentoDto dto = CodigoDescuentoDto.builder()
        .codigo("FRAUDE100")
        .porcentajeDescuento(new BigDecimal("100.00"))
        .build();
    
    Set<ConstraintViolation<CodigoDescuentoDto>> violations = validator.validate(dto);
    assertFalse(violations.isEmpty());
}
```

## Estimación Total: 4 horas

