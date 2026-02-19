package com.eduardo.ecommerce.model.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
public class OrdenDeCompraDto {
    private Integer id;
    private Integer proveedorId;
    private String proveedorNombre;
    private Date fechaCreacion;
    private Date fechaRecepcion;
    private String estado;
    private BigDecimal total;
    private List<DetalleOrdenDeCompraDto> detalle;
}
