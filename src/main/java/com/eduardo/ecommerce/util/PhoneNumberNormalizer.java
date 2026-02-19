package com.eduardo.ecommerce.util;

import org.springframework.stereotype.Component;

/**
 * ✅ ALTO-011 FIX: Servicio de normalización y formateo de números telefónicos
 *
 * Normaliza diferentes formatos de entrada a formato estándar para almacenamiento
 * y proporciona formateo para visualización en UI.
 */
@Component
public class PhoneNumberNormalizer {

    private static final String DEFAULT_COUNTRY_CODE = "+52"; // México

    /**
     * Normaliza un número de teléfono a formato estándar para almacenamiento
     * Ejemplo: "81 1234 5678" -> "+528112345678"
     */
    public String normalize(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }

        // Remover todos los caracteres no numéricos excepto +
        String cleaned = phone.replaceAll("[^0-9+]", "");

        // Si ya tiene código de país
        if (cleaned.startsWith("+")) {
            return cleaned;
        }

        // Si tiene 10 dígitos (México sin código de país)
        if (cleaned.length() == 10) {
            return DEFAULT_COUNTRY_CODE + cleaned;
        }

        // Si tiene 12 dígitos y empieza con 52 (México)
        if (cleaned.length() == 12 && cleaned.startsWith("52")) {
            return "+" + cleaned;
        }

        // Si tiene 11 dígitos y empieza con 1 (Estados Unidos/Canadá)
        if (cleaned.length() == 11 && cleaned.startsWith("1")) {
            return "+" + cleaned;
        }

        // Para otros países, agregar + si no lo tiene
        if (cleaned.length() >= 10 && cleaned.length() <= 15) {
            return "+" + cleaned;
        }

        // Retornar como está si no encaja en ningún patrón conocido
        return cleaned;
    }

    /**
     * Formatea un número normalizado para mostrar al usuario
     * Ejemplo: "+528112345678" -> "+52 81 1234 5678"
     */
    public String format(String phone) {
        if (phone == null || phone.isBlank()) {
            return "";
        }

        String cleaned = phone.replaceAll("[^0-9+]", "");

        // Formato para México (+52)
        if (cleaned.startsWith("+52") && cleaned.length() == 13) {
            return String.format("%s %s %s %s",
                cleaned.substring(0, 3),   // +52
                cleaned.substring(3, 5),   // 81
                cleaned.substring(5, 9),   // 1234
                cleaned.substring(9, 13)   // 5678
            );
        }

        // Formato para Estados Unidos/Canadá (+1)
        if (cleaned.startsWith("+1") && cleaned.length() == 12) {
            return String.format("%s (%s) %s-%s",
                cleaned.substring(0, 2),   // +1
                cleaned.substring(2, 5),   // 555
                cleaned.substring(5, 8),   // 123
                cleaned.substring(8, 12)   // 4567
            );
        }

        // Para otros formatos, formato genérico
        if (cleaned.startsWith("+") && cleaned.length() >= 10) {
            // Separar código de país del número
            String withoutPlus = cleaned.substring(1);
            if (withoutPlus.length() >= 10) {
                String countryPart = withoutPlus.substring(0, withoutPlus.length() - 10);
                String numberPart = withoutPlus.substring(withoutPlus.length() - 10);

                return String.format("+%s %s %s %s",
                    countryPart,
                    numberPart.substring(0, 2),
                    numberPart.substring(2, 6),
                    numberPart.substring(6, 10)
                );
            }
        }

        return phone;
    }

    /**
     * Verifica si dos teléfonos son iguales (ignorando formato)
     */
    public boolean areEqual(String phone1, String phone2) {
        String normalized1 = normalize(phone1);
        String normalized2 = normalize(phone2);

        if (normalized1 == null && normalized2 == null) {
            return true;
        }
        if (normalized1 == null || normalized2 == null) {
            return false;
        }

        return normalized1.equals(normalized2);
    }

    /**
     * Obtiene solo los dígitos del número (sin código de país)
     * Útil para búsquedas o comparaciones
     */
    public String extractDigits(String phone) {
        if (phone == null || phone.isBlank()) {
            return "";
        }

        String normalized = normalize(phone);
        if (normalized == null) {
            return "";
        }

        // Remover + y código de país para México
        if (normalized.startsWith("+52") && normalized.length() == 13) {
            return normalized.substring(3); // Solo los 10 dígitos del número
        }

        // Para otros países, remover + y devolver los dígitos
        return normalized.substring(1);
    }

    /**
     * Valida si un teléfono parece ser de México
     */
    public boolean isMexicanNumber(String phone) {
        String normalized = normalize(phone);
        return normalized != null && normalized.startsWith("+52");
    }

    /**
     * Obtiene el código de país de un número normalizado
     */
    public String getCountryCode(String phone) {
        String normalized = normalize(phone);
        if (normalized == null || !normalized.startsWith("+")) {
            return null;
        }

        // Para México
        if (normalized.startsWith("+52")) {
            return "52";
        }

        // Para Estados Unidos/Canadá
        if (normalized.startsWith("+1")) {
            return "1";
        }

        // Para otros países, extraer hasta encontrar el número de 10 dígitos
        String withoutPlus = normalized.substring(1);
        if (withoutPlus.length() >= 10) {
            return withoutPlus.substring(0, withoutPlus.length() - 10);
        }

        return null;
    }
}
