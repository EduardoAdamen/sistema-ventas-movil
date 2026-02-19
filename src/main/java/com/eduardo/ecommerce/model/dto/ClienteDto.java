package com.eduardo.ecommerce.model.dto;

import com.eduardo.ecommerce.validation.PhoneNumber;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClienteDto implements Serializable {

    private Integer id;

    @NotBlank(message = "El nombre es requerido")
    @Size(max = 100, message = "El nombre no puede exceder los 100 caracteres")
    private String nombre;

    @NotBlank(message = "El apellido es requerido")
    @Size(max = 100, message = "El apellido no puede exceder los 100 caracteres")
    private String apellido;

    // ✅ ALTO-011 FIX: Validación flexible de teléfono
    @PhoneNumber(
        optional = true,
        message = "Formato de teléfono inválido. Ejemplos válidos: 8112345678, +52 81 1234 5678"
    )
    private String telefono;

    private String email;

    private Integer usuarioId;

    private Date fechaRegistro;

    private String registrationChannel;

    private Boolean enabled;

    private Long totalCompras;        // Total de pedidos realizados
    private Double montoTotalGastado; // Suma total gastada
    private Date ultimaCompra;        // Fecha del último pedido
    private String estadoUltimoPedido;
}