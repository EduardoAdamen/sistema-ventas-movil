package com.eduardo.ecommerce.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * DTO para Items del Carrito
 * USO: EXCLUSIVO para canal ONLINE
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ItemCarritoDto implements Serializable {

    private Integer id;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 1, message = "La cantidad mínima es 1")
    @Max(value = 100, message = "La cantidad máxima en carrito web es 100 unidades")
    private Integer cantidad;

    @NotNull(message = "El ID del producto es obligatorio")
    private Integer productoId;

    private String productoNombre;
    private BigDecimal productoPrecio;

    /**
     * ✅ AGREGADO: Stock disponible del producto
     * Permite al frontend web mostrar:
     * - "Solo quedan X unidades"
     * - Deshabilitar botón si stock = 0
     * - Ajustar cantidad máxima en selector
     */
    private Integer productoStock;

    private BigDecimal subtotal;
}
