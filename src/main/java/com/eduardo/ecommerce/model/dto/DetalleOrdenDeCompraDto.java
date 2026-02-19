package com.eduardo.ecommerce.model.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class DetalleOrdenDeCompraDto {
    private Integer id;
    private Integer productoId;
    private String productoNombre;
    private int cantidad;
    private BigDecimal costoUnitario;
    private BigDecimal subtotal;
}
