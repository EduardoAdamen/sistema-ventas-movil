package com.eduardo.ecommerce.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * ✅ ALTO-011 FIX: Validador flexible para números de teléfono
 *
 * Acepta múltiples formatos:
 * - Nacional: 8112345678 (10 dígitos)
 * - Con código país: +528112345678, +52 81 1234 5678
 * - Formateado: 81-1234-5678, (81) 1234-5678
 */
public class PhoneNumberValidator implements ConstraintValidator<PhoneNumber, String> {

    private boolean optional;

    @Override
    public void initialize(PhoneNumber annotation) {
        this.optional = annotation.optional();
    }

    @Override
    public boolean isValid(String phone, ConstraintValidatorContext context) {
        // Si es opcional y está vacío, es válido
        if (phone == null || phone.isBlank()) {
            return optional;
        }

        // Limpiar espacios y caracteres especiales para validar
        String cleanPhone = phone.replaceAll("[\\s.()-]", "");

        // Validar longitud mínima y máxima
        if (cleanPhone.length() < 10 || cleanPhone.length() > 15) {
            return false;
        }

        // Si empieza con +, validar código de país
        if (cleanPhone.startsWith("+")) {
            String phoneNumber = cleanPhone.substring(1);
            // Debe tener solo dígitos después del +
            if (!phoneNumber.matches("\\d{10,14}")) {
                return false;
            }
            // Códigos de país válidos (1-3 dígitos)
            if (phoneNumber.length() >= 10) {
                String countryCode = phoneNumber.substring(0, phoneNumber.length() - 10);
                return countryCode.length() >= 1 && countryCode.length() <= 3;
            }
            return false;
        }

        // Solo dígitos para formato nacional
        if (!cleanPhone.matches("\\d{10,15}")) {
            return false;
        }

        // Validaciones adicionales para México (opcional)
        if (cleanPhone.length() == 10) {
            // Formato nacional México: primer dígito no puede ser 0 o 1
            return !cleanPhone.startsWith("0") && !cleanPhone.startsWith("1");
        }

        // Para números con código de país sin + (ej: 528112345678)
        if (cleanPhone.length() == 12 && cleanPhone.startsWith("52")) {
            String nationalNumber = cleanPhone.substring(2);
            return !nationalNumber.startsWith("0") && !nationalNumber.startsWith("1");
        }

        return true;
    }

    /**
     * Método helper para validación programática
     */
    public static boolean isValidPhone(String phone, boolean optional) {
        PhoneNumberValidator validator = new PhoneNumberValidator();
        validator.optional = optional;
        return validator.isValid(phone, null);
    }
}
