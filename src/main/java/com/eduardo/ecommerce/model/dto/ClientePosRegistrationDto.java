package com.eduardo.ecommerce.model.dto;

import com.eduardo.ecommerce.validation.PhoneNumber;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;

/**
 * ✅ ALTO-011 FIX: ClientePosRegistrationDto con validación flexible de teléfono
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClientePosRegistrationDto implements Serializable {

    @NotBlank(message = "El nombre es requerido")
    @Size(max = 100)
    private String nombre;

    @NotBlank(message = "El apellido es requerido")
    @Size(max = 100)
    private String apellido;

    // ✅ ALTO-011 FIX: Validación flexible de teléfono (requerido para clientes POS)
    @NotBlank(message = "El teléfono es requerido para clientes POS")
    @PhoneNumber(
        optional = false,
        message = "Formato de teléfono inválido. Ejemplos válidos: 8112345678, +52 81 1234 5678"
    )
    private String telefono;

    // Fiscales
    @Pattern(regexp = "^[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}$", message = "RFC inválido", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String rfc;

    @Size(max = 200)
    private String razonSocial;

    @Size(max = 5, message = "Código de régimen fiscal inválido")
    private String regimenFiscal;

    @Pattern(regexp = "^[0-9]{5}$", message = "El CP debe tener 5 dígitos")
    private String codigoPostal;

    private String direccionFiscal;
    private String usoCfdi;
    private String emailFacturacion;

    // Operativos
    private String notas;
    private String vendedorAsignado;

    @Builder.Default
    private Boolean esFrecuente = false;

    @Builder.Default
    private Double descuentoPreferencial = 0.0;

    // --- CAMBIO AQUÍ: ID Único ---
    private Integer categoriaId;
}