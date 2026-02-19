package com.eduardo.ecommerce.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO específico para las estadísticas de Clientes ONLINE.
 * Los nombres de las propiedades coinciden con el frontend de Angular.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ClienteOnlineStatsSummaryDto {

    private long clientesOnlineHoy;
    private long clientesOnlineSemana;
    private long clientesOnlineMes;
    private long totalClientesOnline;

}