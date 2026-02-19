package com.eduardo.ecommerce.model.dto;

import lombok.Builder;
import lombok.Data;
import java.io.Serializable;

@Data
@Builder
public class LowStockProductDto implements Serializable {
    private Integer id;
    private String nombre;
    private Integer stock;
}