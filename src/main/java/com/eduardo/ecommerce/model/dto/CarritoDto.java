package com.eduardo.ecommerce.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * DTO para Carrito de Compras
 * USO: EXCLUSIVO para canal ONLINE (tienda web)
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CarritoDto implements Serializable {

    private Integer id;
    private Integer clienteId;
    private List<ItemCarritoDto> items;
    private BigDecimal total;

    /**
     * ✅ AGREGADO: Total de items (suma de cantidades)
     * Útil para badge en el header del sitio web
     */
    private Integer totalItems;
}