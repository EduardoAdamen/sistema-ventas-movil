package com.eduardo.ecommerce.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;

/**
 * DTO para Direcciones de Envío
 * USO PRINCIPAL: Canal ONLINE (obligatorio)
 * USO SECUNDARIO: Canal POS cuando requiere envío posterior (opcional)
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DireccionDto implements Serializable {

    private Integer id;

    @NotBlank(message = "La calle es requerida")
    @Size(max = 255, message = "La calle no puede exceder los 255 caracteres")
    private String calle;

    @NotBlank(message = "La ciudad es requerida")
    @Size(max = 100, message = "La ciudad no puede exceder los 100 caracteres")
    private String ciudad;

    @NotBlank(message = "El código postal es requerido")
    @Size(max = 10, message = "El código postal no puede exceder los 10 caracteres")
    private String codigoPostal;

    @NotBlank(message = "El país es requerido")
    @Size(max = 100, message = "El país no puede exceder los 100 caracteres")
    private String pais;

    private Integer clienteId;

    /**
     * ✅ AGREGADO: Indica si es la dirección predeterminada
     * Útil para selección automática en checkout web
     */
    private Boolean esPredeterminada;
}