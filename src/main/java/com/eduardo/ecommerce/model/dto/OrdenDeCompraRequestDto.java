package com.eduardo.ecommerce.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class OrdenDeCompraRequestDto {
    private Integer proveedorId;
    private List<DetalleOrdenDeCompraDto> detalle;
}
