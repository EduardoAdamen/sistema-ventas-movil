package com.eduardo.ecommerce.model.dto;

import com.eduardo.ecommerce.validation.PhoneNumber;
import com.eduardo.ecommerce.validation.StrongPassword;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

/**
 * ✅ ALTO-007 FIX: RegisterRequestDto con validación de contraseña fuerte
 * ✅ ALTO-011 FIX: RegisterRequestDto con validación flexible de teléfono
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequestDto implements Serializable {

    @NotBlank(message = "El nombre es requerido")
    @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
    private String nombre;

    @NotBlank(message = "El apellido es requerido")
    @Size(min = 2, max = 100, message = "El apellido debe tener entre 2 y 100 caracteres")
    private String apellido;

    // ✅ ALTO-011 FIX: Nueva validación flexible de teléfono
    @PhoneNumber(
        optional = true,
        message = "El teléfono debe tener entre 10 y 15 dígitos. Formatos válidos: 8112345678, +52 81 1234 5678"
    )
    private String telefono;

    @NotBlank(message = "El email es requerido")
    @Email(message = "El formato del email no es válido")
    private String email;

    // ✅ ALTO-007 FIX: Validación de contraseña fuerte
    @NotBlank(message = "La contraseña es requerida")
    @StrongPassword
    private String password;
}