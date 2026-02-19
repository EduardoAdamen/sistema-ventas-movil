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
 * ✅ ALTO-011 FIX: ClientePosUpdateDto con validación flexible de teléfono
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClientePosUpdateDto implements Serializable {

    @NotBlank
    @Size(max = 100)
    private String nombre;

    @NotBlank
    @Size(max = 100)
    private String apellido;

    // ✅ ALTO-011 FIX: Validación flexible de teléfono
    @PhoneNumber(
        optional = false,
        message = "Formato de teléfono inválido. Ejemplos válidos: 8112345678, +52 81 1234 5678"
    )
    private String telefono;

    // Fiscales
    @Pattern(regexp = "^[A-ZÑ&]{3,4}[0-9]{6}[A-Z0-9]{3}$", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String rfc;
    private String razonSocial;
    private String regimenFiscal;
    private String codigoPostal;
    private String direccionFiscal;
    private String usoCfdi;
    private String emailFacturacion;

    // Operativos
    private String notas;
    private String vendedorAsignado;
    private Boolean esFrecuente;
    private Double descuentoPreferencial;

    private Boolean activo;

    // --- CAMBIO AQUÍ: ID Único ---
    private Integer categoriaId;
}