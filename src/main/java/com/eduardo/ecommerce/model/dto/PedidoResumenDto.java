package com.eduardo.ecommerce.model.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PedidoResumenDto {
    private Integer id;
    private Date fechaPedido;
    private String estado;
    private BigDecimal total; // ✅ BigDecimal en lugar de double
    private Integer cantidadProductos;
    private List<ProductoResumenDto> productos;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ProductoResumenDto {
        private Integer productoId;
        private String nombre;
        private Integer cantidad;
        private BigDecimal precioUnitario; // ✅ BigDecimal en lugar de Double
    }
}