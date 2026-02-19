package com.eduardo.ecommerce.model.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * DTO para códigos de descuento
 *
 * CRÍTICO-004-006 FIX: Validaciones financieras integradas
 *
 * @since CRÍTICO-004-006 fix
 */
@Data
@Builder
public class CodigoDescuentoDto implements Serializable {

    private Integer id;

    @NotBlank(message = "El código es requerido")
    @Size(min = 3, max = 50, message = "El código debe tener entre 3 y 50 caracteres")
    @Pattern(regexp = "^[A-Z0-9_-]+$", message = "El código solo puede contener letras mayúsculas, números, guiones y guiones bajos")
    private String codigo;

    /**
     * CRÍTICO-004-006 FIX: Validaciones estrictas de porcentaje de descuento
     */
    @NotNull(message = "El porcentaje de descuento es requerido")
    @DecimalMin(value = "0.01", message = "El descuento debe ser mayor a 0%")
    @DecimalMax(value = "50.00", message = "El descuento no puede exceder el 50% por seguridad financiera")
    @Digits(integer = 2, fraction = 2, message = "El porcentaje debe tener máximo 2 enteros y 2 decimales")
    private BigDecimal porcentajeDescuento;

    @Future(message = "La fecha de expiración debe ser futura")
    private Date fechaExpiracion;

    /**
     * CRÍTICO-004-006 FIX: Validación adicional de lógica de negocio
     */
    @AssertTrue(message = "Configuración de descuento inválida")
    private boolean isValidDiscount() {
        // El código no debe estar vacío después del trim
        if (codigo != null && codigo.trim().isEmpty()) {
            return false;
        }

        // Porcentaje debe estar en rango válido
        if (porcentajeDescuento != null) {
            return porcentajeDescuento.compareTo(new BigDecimal("0.01")) >= 0
                && porcentajeDescuento.compareTo(new BigDecimal("50.00")) <= 0;
        }

        return true;
    }
}