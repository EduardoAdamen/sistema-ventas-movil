package com.eduardo.ecommerce.model.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Builder
public class ProductoDto implements Serializable {
    private Integer id;

    @NotBlank(message = "El SKU es requerido")
    @Size(max = 50, message = "El SKU no puede exceder 50 caracteres")
    private String sku;

    @Size(max = 50, message = "El código de barras no puede exceder 50 caracteres")
    private String codigoBarras;

    @NotBlank(message = "El nombre es requerido")
    @Size(max = 255, message = "El nombre no puede exceder los 255 caracteres")
    private String nombre;

    @NotBlank(message = "La descripción es requerida")
    private String descripcion;

    @NotNull(message = "El precio es requerido")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor a 0")
    private BigDecimal precio;

    @DecimalMin(value = "0.0", message = "El peso no puede ser negativo")
    private BigDecimal peso;

    @Size(max = 100, message = "Las dimensiones no pueden exceder 100 caracteres")
    private String dimensiones;

    @NotNull(message = "El stock es requerido")
    @Min(value = 0, message = "El stock no puede ser negativo")
    @Max(value = 999999, message = "El stock no puede exceder 999,999 unidades")
    private Integer stock;

    @Min(value = 0, message = "El stock mínimo no puede ser negativo")
    private Integer stockMinimo;

    @Size(max = 30, message = "La unidad de medida no puede exceder 30 caracteres")
    private String unidadMedida;

    private String imagenUrl;

    private Boolean activo;

    private Boolean destacado;

    private Boolean oferta;

    @Size(max = 255, message = "Los tags no pueden exceder 255 caracteres")
    private String tags;

    private Integer marcaId;

    @NotNull(message = "La categoría es requerida")
    private Integer categoriaId;

    private java.util.Date fechaCreacion;
    private java.util.Date fechaActualizacion;
}