package com.eduardo.ecommerce.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

/**
 * ✅ ALTO-007 FIX: Validador para contraseñas fuertes
 *
 * Implementa la lógica de validación para @StrongPassword
 */
public class StrongPasswordValidator implements ConstraintValidator<StrongPassword, String> {

    /**
     * Patrón regex para validar contraseñas fuertes:
     * - (?=.*[a-z]): Al menos una minúscula
     * - (?=.*[A-Z]): Al menos una mayúscula
     * - (?=.*\d): Al menos un dígito
     * - (?=.*[@$!%*?&]): Al menos un carácter especial
     * - [A-Za-z\d@$!%*?&]{8,}: Solo estos caracteres y mínimo 8 de longitud
     */
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
        "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$"
    );

    @Override
    public void initialize(StrongPassword constraintAnnotation) {
        // Inicialización si es necesaria
    }

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        // Null es manejado por @NotBlank, aquí solo validamos estructura
        if (password == null) {
            return true; // Dejar que @NotBlank maneje null
        }

        // Validar que cumple con el patrón de contraseña fuerte
        return PASSWORD_PATTERN.matcher(password).matches();
    }

    /**
     * Método helper para validar contraseñas programáticamente
     * Útil para tests y validaciones manuales
     */
    public static boolean isStrongPassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            return false;
        }
        return PASSWORD_PATTERN.matcher(password).matches();
    }

    /**
     * Método helper para obtener detalles específicos de qué falla en la contraseña
     * Útil para dar feedback específico al usuario
     */
    public static String getPasswordValidationDetails(String password) {
        if (password == null || password.trim().isEmpty()) {
            return "La contraseña no puede estar vacía";
        }

        StringBuilder details = new StringBuilder();

        if (password.length() < 8) {
            details.append("• Debe tener al menos 8 caracteres\n");
        }

        if (!password.matches(".*[a-z].*")) {
            details.append("• Debe contener al menos una minúscula (a-z)\n");
        }

        if (!password.matches(".*[A-Z].*")) {
            details.append("• Debe contener al menos una mayúscula (A-Z)\n");
        }

        if (!password.matches(".*\\d.*")) {
            details.append("• Debe contener al menos un número (0-9)\n");
        }

        if (!password.matches(".*[@$!%*?&].*")) {
            details.append("• Debe contener al menos un carácter especial (@$!%*?&)\n");
        }

        if (!password.matches("^[A-Za-z\\d@$!%*?&]*$")) {
            details.append("• Solo puede contener letras, números y estos caracteres especiales: @$!%*?&\n");
        }

        return details.length() > 0 ? details.toString().trim() : "La contraseña es válida";
    }
}
