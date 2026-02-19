package com.eduardo.ecommerce.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;

@Data
@Builder
public class PedidoRequestDto implements Serializable {

    @NotNull(message = "La dirección es requerida")
    private Integer direccionId;

    private String codigoDescuento;
}