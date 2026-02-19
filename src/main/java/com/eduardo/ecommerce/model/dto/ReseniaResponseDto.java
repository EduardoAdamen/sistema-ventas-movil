package com.eduardo.ecommerce.model.dto;

import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;

@Data
@Builder
public class ReseniaResponseDto implements Serializable {

    private Integer id;
    private String comentario;
    private Integer calificacion;
    private Date fecha;

    // Información del Cliente que el frontend necesita
    private Integer clienteId;
    private String clienteNombre;

    // Información del Producto
    private Integer productoId;
    private String productoNombre; // Útil para la vista
}