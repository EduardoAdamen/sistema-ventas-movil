package com.eduardo.ecommerce.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

/**
 * Configuración de validación de archivos
 *
 * CRÍTICO-008 FIX: Validación estricta de archivos subidos
 *
 * Características:
 * - Lista blanca de extensiones permitidas
 * - Lista blanca de tipos MIME
 * - Validación de magic bytes (firma real del archivo)
 * - Límites de tamaño configurables
 * - Prevención de path traversal
 *
 * @author Sistema de Seguridad
 * @since CRÍTICO-008 fix
 */
@Slf4j
@Data
@Configuration
public class FileValidationConfig {

    // ====================================================================
    // CONFIGURACIÓN DE EXTENSIONES PERMITIDAS
    // ====================================================================

    @Value("${file.validation.allowed-extensions:.jpg,.jpeg,.png,.gif,.webp}")
    private String allowedExtensionsStr;

    @Value("${file.validation.allowed-content-types:image/jpeg,image/png,image/gif,image/webp}")
    private String allowedContentTypesStr;

    // ====================================================================
    // CONFIGURACIÓN DE LÍMITES DE TAMAÑO
    // ====================================================================

    @Value("${file.validation.max-size-bytes:5242880}") // 5MB por defecto
    private long maxFileSizeBytes;

    @Value("${file.validation.min-size-bytes:100}") // 100 bytes mínimo
    private long minFileSizeBytes;

    // ====================================================================
    // CONFIGURACIÓN DE VALIDACIÓN ESTRICTA
    // ====================================================================

    @Value("${file.validation.validate-magic-bytes:true}")
    private boolean validateMagicBytes;

    @Value("${file.validation.prevent-path-traversal:true}")
    private boolean preventPathTraversal;

    @Value("${file.validation.sanitize-filename:true}")
    private boolean sanitizeFilename;

    // ====================================================================
    // MÉTODOS DE VALIDACIÓN
    // ====================================================================

    /**
     * Obtiene el conjunto de extensiones permitidas
     */
    public Set<String> getAllowedExtensions() {
        return Set.of(allowedExtensionsStr.toLowerCase().split(","));
    }

    /**
     * Obtiene el conjunto de tipos MIME permitidos
     */
    public Set<String> getAllowedContentTypes() {
        return Set.of(allowedContentTypesStr.toLowerCase().split(","));
    }

    /**
     * Valida si una extensión está permitida
     */
    public boolean isExtensionAllowed(String extension) {
        return getAllowedExtensions().contains(extension.toLowerCase());
    }

    /**
     * Valida si un tipo MIME está permitido
     */
    public boolean isContentTypeAllowed(String contentType) {
        return contentType != null && getAllowedContentTypes().contains(contentType.toLowerCase());
    }

    /**
     * Valida si el tamaño del archivo está dentro de los límites
     */
    public boolean isFileSizeValid(long fileSize) {
        return fileSize >= minFileSizeBytes && fileSize <= maxFileSizeBytes;
    }

    /**
     * Log de configuración al arranque
     */
    public void logConfiguration() {
        log.info("📁 Configuración de validación de archivos:");
        log.info("   📎 Extensiones permitidas: {}", getAllowedExtensions());
        log.info("   🎭 Tipos MIME permitidos: {}", getAllowedContentTypes());
        log.info("   📏 Tamaño mínimo: {} bytes", minFileSizeBytes);
        log.info("   📏 Tamaño máximo: {} MB", maxFileSizeBytes / 1024 / 1024);
        log.info("   🔍 Validar magic bytes: {}", validateMagicBytes);
        log.info("   🛡️ Prevenir path traversal: {}", preventPathTraversal);
        log.info("   🧹 Sanitizar nombres: {}", sanitizeFilename);
    }
}
