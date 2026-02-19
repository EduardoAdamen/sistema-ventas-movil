package com.eduardo.ecommerce.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;

@Data
@Builder
public class MarcaDto implements Serializable {
    private Integer id;

    @NotBlank(message = "El nombre de la marca es requerido")
    @Size(max = 100)
    private String nombre;

    @Size(max = 500)
    private String descripcion;
}