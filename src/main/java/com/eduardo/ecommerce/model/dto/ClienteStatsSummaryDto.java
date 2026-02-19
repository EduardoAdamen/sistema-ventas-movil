package com.eduardo.ecommerce.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ClienteStatsSummaryDto {
    private long totalHoy;
    private long totalSemana;
    private long totalMes;
    private long totalOnline;
    private long totalPos;
}
