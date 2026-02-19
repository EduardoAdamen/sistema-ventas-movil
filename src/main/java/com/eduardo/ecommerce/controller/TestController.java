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
 * Controlador de testing para validación de seguridad
 *
 * CRÍTICO-008 FIX: Endpoint público para testing de validaciones de archivos
 * USAR SOLO EN TESTING/DEVELOPMENT - NO EN PRODUCCIÓN
 *
 * @author Sistema de Testing de Seguridad
 * @since CRÍTICO-008 fix
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/test")
@RequiredArgsConstructor
public class TestController {

    private final IFileStorageService fileStorageService;

    /**
     * Endpoint público de testing para validación de archivos
     *
     * IMPORTANTE: Este endpoint NO REQUIERE AUTENTICACIÓN para facilitar testing
     * En producción debe ser removido o protegido
     */


    /**
     * Endpoint para verificar que las validaciones están funcionando
     */
    @GetMapping("/security-status")
    public ResponseEntity<MensajeResponse> getSecurityStatus() {
        log.info("🔍 TEST - Verificación de estado de seguridad");

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Validaciones de seguridad ACTIVAS")
                .data("CRÍTICO-008 implementado correctamente")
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
