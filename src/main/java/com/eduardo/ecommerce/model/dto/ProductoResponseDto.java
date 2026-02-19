package com.eduardo.ecommerce.model.dto;

import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Builder
public class ProductoResponseDto implements Serializable {
    private Integer id;
    private String sku;
    private String codigoBarras;
    private String nombre;
    private String descripcion;
    private BigDecimal precio;
    private BigDecimal peso;
    private String dimensiones;
    private Integer stock;
    private Integer stockMinimo;
    private String unidadMedida;
    private String imagenUrl;
    private Boolean activo;
    private Boolean destacado;
    private Boolean oferta;
    private String tags;
    private Integer categoriaId;
    private String categoriaNombre;
    private Integer marcaId;
    private String marcaNombre;
    private java.util.Date fechaCreacion;
    private java.util.Date fechaActualizacion;
}