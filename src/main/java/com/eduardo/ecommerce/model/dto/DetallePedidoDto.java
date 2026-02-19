package com.eduardo.ecommerce.model.dto;

import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Builder
public class DetallePedidoDto implements Serializable {

    private Integer id;
    private Integer cantidad;
    private BigDecimal precioUnitario;
    private Integer productoId;
    private String productoNombre;
    private BigDecimal subtotal;
}