package com.eduardo.ecommerce.model.dto;

import com.eduardo.ecommerce.model.entity.OrderChannel;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
@Builder
public class PedidoResponseDto implements Serializable {

    private Integer id;
    private Date fechaCreacion;
    private String estado;
    private OrderChannel channel;
    private BigDecimal total;
    private Integer clienteId;
    private String clienteNombre;
    private DireccionDto direccion;
    private List<DetallePedidoDto> detalles;
}