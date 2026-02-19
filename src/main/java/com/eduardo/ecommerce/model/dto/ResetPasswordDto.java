package com.eduardo.ecommerce.model.dto;

import com.eduardo.ecommerce.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ✅ ALTO-007 FIX: ResetPasswordDto con validación de contraseña fuerte
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResetPasswordDto {

    // ✅ ALTO-007 FIX: Validación de contraseña fuerte
    @NotBlank(message = "La nueva contraseña es requerida")
    @StrongPassword
    private String newPassword;
}