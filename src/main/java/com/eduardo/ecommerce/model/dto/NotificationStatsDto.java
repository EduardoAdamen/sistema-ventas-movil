package com.eduardo.ecommerce.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationStatsDto {
    private Integer nuevosClientesOnline;
    private Integer nuevosPedidosOnline;
    private Integer nuevosPedidosPOS;
    private Integer clientesRegistradosHoy;
    private Integer pedidosHoy;
}