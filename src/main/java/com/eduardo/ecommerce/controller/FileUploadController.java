package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IFileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Date;

/**
 * Controlador para subida de archivos
 *
 * CRÍTICO-008 FIX: Delegamos todas las validaciones al FileStorageService
 * que implementa validaciones estrictas de seguridad
 *
 * @since CRÍTICO-008 fix
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/admin/uploads")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
@RequiredArgsConstructor
public class FileUploadController {

    private final IFileStorageService fileStorageService;

    /**
     * Upload de imagen con validaciones estrictas
     *
     * CRÍTICO-008 FIX: El servicio implementa todas las validaciones:
     * - Tamaño de archivo
     * - Tipo MIME
     * - Magic bytes
     * - Prevención path traversal
     * - Lista blanca de extensiones
     */
    @PostMapping("/imagen")
    public ResponseEntity<MensajeResponse> uploadImage(@RequestParam("file") MultipartFile file,
                                                     HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);
        log.info("📁 Solicitud de upload de imagen - IP: {}, Archivo: {}",
                 clientIp, file.getOriginalFilename());

        // ✅ MEDIO-012 FIX: Delegar manejo de excepciones a GlobalExceptionHandler
        // CRÍTICO-008 FIX: Todas las validaciones se hacen en el servicio
        String fileUrl = fileStorageService.save(file);

        log.info("✅ Upload exitoso - IP: {}, URL: {}", clientIp, fileUrl);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Imagen subida correctamente")
                .data(fileUrl)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Eliminar imagen (endpoint administrativo)
     */
    @DeleteMapping("/imagen")
    public ResponseEntity<MensajeResponse> deleteImage(@RequestParam("url") String fileUrl,
                                                     HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);
        log.info("🗑️ Solicitud de eliminación - IP: {}, URL: {}", clientIp, fileUrl);

        // ✅ MEDIO-012 FIX: Delegar manejo de excepciones a GlobalExceptionHandler
        fileStorageService.delete(fileUrl);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Imagen eliminada correctamente")
                .data(null)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Obtener IP real del cliente
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xRealIp = request.getHeader("X-Real-IP");
        String xForwardedFor = request.getHeader("X-Forwarded-For");

        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }
}