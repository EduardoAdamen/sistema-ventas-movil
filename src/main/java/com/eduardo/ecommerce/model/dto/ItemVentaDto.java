package com.eduardo.ecommerce.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * DTO para Items de Venta POS
 * 
 * CRÍTICO-004-006 FIX: Validaciones financieras integradas
 * 
 * USO: EXCLUSIVO para canal POS (ventas en tienda física)
 *
 * Diferencia con ItemCarritoDto:
 * - Límite mayor (1000 vs 100) para ventas mayoristas
 * - No requiere stock en respuesta (validación es inmediata)
 * - Permite precio manual para descuentos del vendedor
 * - Validaciones de seguridad financiera
 * 
 * @since CRÍTICO-004-006 fix
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ItemVentaDto implements Serializable {

    @NotNull(message = "El ID del producto es obligatorio")
    @Positive(message = "El ID del producto debe ser positivo")
    private Integer productoId;

    @NotNull(message = "La cantidad es obligatoria")
    @Positive(message = "La cantidad debe ser mayor a 0")
    @Max(value = 1000, message = "La cantidad máxima en POS es 1000 unidades por seguridad")
    private Integer cantidad;

    /**
     * CRÍTICO-004-006 FIX: Precio unitario manual para descuentos en POS
     * Si es null, se usa el precio actual del producto
     * SEGURIDAD: Se validará que no exceda el precio original ni sea menor al mínimo permitido
     */
    @DecimalMin(value = "0.01", message = "El precio manual debe ser mayor a $0.01")
    @Digits(integer = 8, fraction = 2, message = "El precio debe tener máximo 8 enteros y 2 decimales")
    private BigDecimal precioUnitarioManual;

    /**
     * OPCIONAL: Nota del vendedor sobre este item
     */
    @Size(max = 500, message = "La nota no puede exceder 500 caracteres")
    private String notaVendedor;

    /**
     * CRÍTICO-004-006 FIX: Validación de negocio adicional
     * Cambiado a public para acceso desde tests
     */
    public boolean isValidForPos() {
        // Validaciones adicionales de negocio
        if (cantidad != null && cantidad > 1000) {
            return false;
        }
        
        if (precioUnitarioManual != null && precioUnitarioManual.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        
        return true;
    }
}