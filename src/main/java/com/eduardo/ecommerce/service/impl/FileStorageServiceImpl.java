package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.config.FileValidationConfig;
import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.service.IFileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Implementación del servicio de almacenamiento de archivos
 *
 * CRÍTICO-008 FIX: Validación estricta de archivos con múltiples capas de seguridad
 *
 * Validaciones implementadas:
 * - Validación de tamaño (min/max)
 * - Lista blanca de tipos MIME
 * - Lista blanca de extensiones
 * - Validación de magic bytes (firma real del archivo)
 * - Prevención de path traversal
 * - Sanitización de nombres de archivo
 * - Logs de auditoría detallados
 *
 * @author Sistema de Almacenamiento Seguro
 * @since CRÍTICO-008 fix
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageServiceImpl implements IFileStorageService {

    private final FileValidationConfig fileValidationConfig;

    @Value("${upload.path}")
    private String uploadPath;

    @Value("${upload.base-url}")
    private String baseUrl;

    // Patrón para nombres de archivo seguros (solo alfanumérico, guiones y puntos)
    private static final Pattern SAFE_FILENAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");

    // Magic bytes conocidos para validación
    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, (byte) 0x50, (byte) 0x4E, (byte) 0x47};
    private static final byte[] GIF_MAGIC = {(byte) 0x47, (byte) 0x49, (byte) 0x46, (byte) 0x38};
    private static final byte[] WEBP_RIFF = {(byte) 0x52, (byte) 0x49, (byte) 0x46, (byte) 0x46};
    private static final byte[] WEBP_WEBP = {(byte) 0x57, (byte) 0x45, (byte) 0x42, (byte) 0x50};

    @Override
    public String save(MultipartFile file) {
        log.info("📁 Iniciando guardado de archivo: {}",
                 file.getOriginalFilename() != null ? file.getOriginalFilename() : "sin nombre");

        // CRÍTICO-008 FIX: Validaciones estrictas de seguridad
        validateFile(file);

        try {
            // 1. Crear el directorio si no existe
            Path uploadDir = Paths.get(uploadPath);
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
                log.info("📂 Directorio de uploads creado: {}", uploadDir);
            }

            // 2. Obtener extensión validada y generar nombre seguro
            String originalFilename = Objects.requireNonNull(file.getOriginalFilename());
            String extension = getValidatedExtension(originalFilename);
            String safeFilename = UUID.randomUUID().toString() + extension;

            // 3. Guardar el archivo en el disco
            Path filePath = uploadDir.resolve(safeFilename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // 4. Validar que el archivo se guardó correctamente
            if (!Files.exists(filePath) || Files.size(filePath) == 0) {
                throw new BadRequestException("Error: el archivo no se guardó correctamente");
            }

            String fileUrl = baseUrl + safeFilename;

            log.info("✅ Archivo guardado exitosamente:");
            log.info("   📝 Original: {}", originalFilename);
            log.info("   🆔 Guardado como: {}", safeFilename);
            log.info("   📊 Tamaño: {} bytes", file.getSize());
            log.info("   🎭 Tipo MIME: {}", file.getContentType());
            log.info("   🌐 URL: {}", fileUrl);

            return fileUrl;

        } catch (IOException ex) {
            log.error("❌ Error al guardar archivo: {}", ex.getMessage(), ex);
            throw new BadRequestException("Error interno al guardar el archivo");
        }
    }

    @Override
    public void delete(String fileUrl) {
        if (fileUrl == null || !fileUrl.startsWith(baseUrl)) {
            log.warn("⚠️ Intento de eliminar URL inválida: {}", fileUrl);
            return;
        }

        try {
            // Extraemos el nombre del archivo de la URL
            String filename = fileUrl.substring(baseUrl.length());

            // Validar que el nombre del archivo es seguro
            if (!SAFE_FILENAME_PATTERN.matcher(filename).matches()) {
                log.warn("⚠️ Nombre de archivo inseguro para eliminación: {}", filename);
                return;
            }

            Path filePath = Paths.get(uploadPath).resolve(filename);

            // Verificar que el archivo está dentro del directorio permitido
            if (!filePath.normalize().startsWith(Paths.get(uploadPath).normalize())) {
                log.warn("🚫 Intento de path traversal detectado en eliminación: {}", filename);
                return;
            }

            if (Files.exists(filePath)) {
                Files.delete(filePath);
                log.info("🗑️ Archivo eliminado: {}", filename);
            } else {
                log.warn("⚠️ Archivo no encontrado para eliminar: {}", filename);
            }

        } catch (IOException e) {
            log.error("❌ Error al eliminar archivo: {} - {}", fileUrl, e.getMessage());
        }
    }

    // ====================================================================
    // MÉTODOS DE VALIDACIÓN (CRÍTICO-008 FIX)
    // ====================================================================

    /**
     * Validación completa del archivo subido
     */
    private void validateFile(MultipartFile file) {
        // 1. Validar que no esté vacío
        if (file.isEmpty()) {
            log.warn("🚫 Rechazo: archivo vacío");
            throw new BadRequestException("El archivo está vacío");
        }

        // 2. Validar tamaño
        if (!fileValidationConfig.isFileSizeValid(file.getSize())) {
            log.warn("🚫 Rechazo: tamaño inválido {} bytes (límites: {}-{} bytes)",
                     file.getSize(), fileValidationConfig.getMinFileSizeBytes(), fileValidationConfig.getMaxFileSizeBytes());
            throw new BadRequestException(String.format(
                "Tamaño de archivo inválido. Debe estar entre %d bytes y %.2f MB",
                fileValidationConfig.getMinFileSizeBytes(),
                fileValidationConfig.getMaxFileSizeBytes() / 1024.0 / 1024.0
            ));
        }

        // 3. Validar nombre de archivo
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.trim().isEmpty()) {
            log.warn("🚫 Rechazo: nombre de archivo nulo o vacío");
            throw new BadRequestException("Nombre de archivo inválido");
        }

        // 4. Prevenir path traversal
        if (fileValidationConfig.isPreventPathTraversal()) {
            String cleanPath = StringUtils.cleanPath(originalFilename);
            if (cleanPath.contains("..") || cleanPath.contains("/") || cleanPath.contains("\\")) {
                log.warn("🚫 Rechazo: path traversal detectado en: {}", originalFilename);
                throw new BadRequestException("Nombre de archivo contiene caracteres peligrosos");
            }
        }

        // 5. Validar tipo MIME
        String contentType = file.getContentType();
        if (!fileValidationConfig.isContentTypeAllowed(contentType)) {
            log.warn("🚫 Rechazo: tipo MIME no permitido: {}", contentType);
            throw new BadRequestException(
                "Tipo de archivo no permitido. Solo se aceptan: " + fileValidationConfig.getAllowedContentTypes()
            );
        }

        // 6. Validar extensión
        String extension = getValidatedExtension(originalFilename);
        if (!fileValidationConfig.isExtensionAllowed(extension)) {
            log.warn("🚫 Rechazo: extensión no permitida: {}", extension);
            throw new BadRequestException(
                "Extensión de archivo no permitida. Solo se aceptan: " + fileValidationConfig.getAllowedExtensions()
            );
        }

        // 7. Validar magic bytes (firma real del archivo)
        if (fileValidationConfig.isValidateMagicBytes() && !isValidImageMagicBytes(file)) {
            log.warn("🚫 Rechazo: magic bytes inválidos para archivo: {}", originalFilename);
            throw new BadRequestException(
                "El contenido del archivo no corresponde a una imagen válida"
            );
        }

        log.info("✅ Archivo validado correctamente: {}", originalFilename);
    }

    /**
     * Obtiene y valida la extensión del archivo
     */
    private String getValidatedExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot == -1) {
            throw new BadRequestException("El archivo debe tener una extensión válida");
        }

        String extension = filename.substring(lastDot).toLowerCase();
        if (extension.length() < 2 || extension.length() > 5) {
            throw new BadRequestException("Extensión de archivo inválida");
        }

        return extension;
    }

    /**
     * CRÍTICO-008 FIX: Validación de magic bytes para verificar que el archivo sea realmente una imagen
     */
    private boolean isValidImageMagicBytes(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 4) {
                return false;
            }

            // JPEG: FF D8 FF
            if (bytes.length >= 3 &&
                bytes[0] == JPEG_MAGIC[0] && bytes[1] == JPEG_MAGIC[1] && bytes[2] == JPEG_MAGIC[2]) {
                log.debug("✅ Magic bytes válidos: JPEG");
                return true;
            }

            // PNG: 89 50 4E 47
            if (bytes.length >= 4 &&
                bytes[0] == PNG_MAGIC[0] && bytes[1] == PNG_MAGIC[1] &&
                bytes[2] == PNG_MAGIC[2] && bytes[3] == PNG_MAGIC[3]) {
                log.debug("✅ Magic bytes válidos: PNG");
                return true;
            }

            // GIF: 47 49 46 38
            if (bytes.length >= 4 &&
                bytes[0] == GIF_MAGIC[0] && bytes[1] == GIF_MAGIC[1] &&
                bytes[2] == GIF_MAGIC[2] && bytes[3] == GIF_MAGIC[3]) {
                log.debug("✅ Magic bytes válidos: GIF");
                return true;
            }

            // WebP: RIFF....WEBP (52 49 46 46 ... 57 45 42 50)
            if (bytes.length >= 12 &&
                bytes[0] == WEBP_RIFF[0] && bytes[1] == WEBP_RIFF[1] &&
                bytes[2] == WEBP_RIFF[2] && bytes[3] == WEBP_RIFF[3] &&
                bytes[8] == WEBP_WEBP[0] && bytes[9] == WEBP_WEBP[1] &&
                bytes[10] == WEBP_WEBP[2] && bytes[11] == WEBP_WEBP[3]) {
                log.debug("✅ Magic bytes válidos: WebP");
                return true;
            }

            log.debug("❌ Magic bytes no reconocidos: {} {} {} {}",
                     String.format("%02X", bytes[0]), String.format("%02X", bytes[1]),
                     String.format("%02X", bytes[2]), bytes.length > 3 ? String.format("%02X", bytes[3]) : "N/A");
            return false;

        } catch (IOException e) {
            log.error("❌ Error al leer bytes del archivo: {}", e.getMessage());
            return false;
        }
    }
}