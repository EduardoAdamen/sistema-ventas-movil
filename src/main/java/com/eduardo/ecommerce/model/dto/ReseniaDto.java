package com.eduardo.ecommerce.model.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;

@Data
@Builder
public class ReseniaDto implements Serializable {

    private Integer id;

    @Size(max = 1000, message = "El comentario no puede exceder los 1000 caracteres")
    private String comentario;

    @NotNull(message = "La calificación es requerida")
    @Min(value = 1, message = "La calificación mínima es 1")
    @Max(value = 5, message = "La calificación máxima es 5")
    private Integer calificacion;

    private Date fecha;
    private Integer clienteId;
    private String clienteNombre;


    private Integer productoId;
}