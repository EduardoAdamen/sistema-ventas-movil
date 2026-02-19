package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IFileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Date;

/**
 * Controlador de test para validaciones de archivos
 *
 * CRÍTICO-008 FIX: Endpoint público para probar las validaciones
 * Solo para testing - en producción debería estar protegido
 *
 * @since CRÍTICO-008 fix
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/test")
@RequiredArgsConstructor
public class FileTestController {

    private final IFileStorageService fileStorageService;

    /**
     * Endpoint público para probar validaciones de archivos
     * SOLO PARA TESTING - En producción debería estar protegido
     */
    @PostMapping("/upload")
    public ResponseEntity<MensajeResponse> testUpload(@RequestParam("file") MultipartFile file,
                                                    HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);
        log.info("🧪 TEST Upload - IP: {}, Archivo: {}, Tamaño: {} bytes",
                 clientIp, file.getOriginalFilename(), file.getSize());

        try {
            // Probar todas las validaciones del servicio
            String fileUrl = fileStorageService.save(file);

            log.info("✅ TEST Upload exitoso - URL: {}", fileUrl);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("✅ VALIDACIONES PASADAS - Archivo guardado correctamente")
                    .data(fileUrl)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (Exception ex) {
            log.warn("❌ TEST Upload fallido - Archivo: {}, Error: {}",
                     file.getOriginalFilename(), ex.getMessage());

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.BAD_REQUEST.value())
                    .success(false)
                    .message("❌ VALIDACIÓN FALLIDA: " + ex.getMessage())
                    .data(null)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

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
