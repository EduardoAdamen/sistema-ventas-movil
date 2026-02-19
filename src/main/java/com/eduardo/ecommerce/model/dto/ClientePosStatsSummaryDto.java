package com.eduardo.ecommerce.model.dto;

import lombok.Builder;
import lombok.Data;
import java.io.Serializable;

/**
 * DTO para estadísticas específicas de clientes POS
 */
@Data
@Builder
public class ClientePosStatsSummaryDto implements Serializable {

    // Totales generales
    private Long totalClientesPOS;
    private Long totalClientesOnline;

    // Registros por período (POS)
    private Long clientesPosHoy;
    private Long clientesPosSemana;
    private Long clientesPosMes;

    // Registros por período (Online)
    private Long clientesOnlineHoy;
    private Long clientesOnlineSemana;
    private Long clientesOnlineMes;

    // Clientes frecuentes POS
    private Long clientesFrecuentes;
    private Double porcentajeFrecuentes;

    // Comparativas de ventas
    private Double ventasTotalesPOS;
    private Double ventasTotalesOnline;
    private Double ticketPromedioPOS;
    private Double ticketPromedioOnline;
}