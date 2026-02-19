package com.eduardo.ecommerce.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * ✅ ALTO-007 FIX: Anotación personalizada para validar contraseñas fuertes
 *
 * Valida que la contraseña tenga:
 * - Al menos 8 caracteres
 * - Al menos una mayúscula (A-Z)
 * - Al menos una minúscula (a-z)
 * - Al menos un número (0-9)
 * - Al menos un carácter especial (@$!%*?&)
 */
@Documented
@Constraint(validatedBy = StrongPasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default "La contraseña debe tener mínimo 8 caracteres, una mayúscula (A-Z), una minúscula (a-z), un número (0-9) y un carácter especial (@$!%*?&)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
