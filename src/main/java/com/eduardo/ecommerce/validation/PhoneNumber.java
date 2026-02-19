package com.eduardo.ecommerce.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * ✅ ALTO-011 FIX: Anotación personalizada para validación flexible de teléfonos
 *
 * Acepta formatos nacionales e internacionales:
 * - Nacional: 8112345678 (10 dígitos)
 * - Con código país: +528112345678, +52 81 1234 5678
 * - Formateado: 81-1234-5678, (81) 1234-5678
 */
@Documented
@Constraint(validatedBy = PhoneNumberValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface PhoneNumber {

    String message() default "Número de teléfono inválido. Formatos válidos: 8112345678, +52 81 1234 5678";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /**
     * Si es true, permite campo vacío/null
     */
    boolean optional() default true;
}
