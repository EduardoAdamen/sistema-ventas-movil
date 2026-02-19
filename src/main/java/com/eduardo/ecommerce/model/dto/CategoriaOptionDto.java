package com.eduardo.ecommerce.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * ✅ ALTO-008 FIX: DTO ligero para selectores y dropdowns
 * Solo contiene la información esencial para formularios
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CategoriaOptionDto implements Serializable {

    private Integer id;

    private String nombre;

    // Opcional: indicar si está activa/disponible
    private Boolean activa;

    // Constructor para queries nativas/JPQL
    public CategoriaOptionDto(Integer id, String nombre) {
        this.id = id;
        this.nombre = nombre;
        this.activa = true; // Por defecto activa
    }
}
