package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.payload.MensajeResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.Map;

/**
 * MEDIO-013 FIX: Controlador para información de versionamiento de API
 */
@RestController
@RequestMapping("/api")
public class ApiInfoController {

    @GetMapping("/info")
    public ResponseEntity<MensajeResponse> getApiInfo() {
        Map<String, Object> apiInfo = Map.of(
            "currentVersion", "v1",
            "supportedVersions", new String[]{"v1"},
            "deprecatedEndpoints", Map.of(
                "/api/v1/categorias/all", Map.of(
                    "deprecated", true,
                    "since", "2026-02",
                    "sunsetDate", "2026-08-01",
                    "successor", "/api/v1/categorias",
                    "reason", "Performance and memory optimization - use paginated endpoint"
                )
            ),
            "versioningPolicy", "/docs/API-VERSIONING.md",
            "contactEmail", "backend-team@empresa.com"
        );

        return ResponseEntity.ok(
            MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Información de versionamiento de API")
                .data(apiInfo)
                .build()
        );
    }

    @GetMapping("/v1/info")
    public ResponseEntity<MensajeResponse> getV1Info() {
        Map<String, Object> v1Info = Map.of(
            "version", "v1",
            "status", "current",
            "releaseDate", "2026-01-01",
            "features", new String[]{
                "Autenticación JWT",
                "CRUD de productos y categorías",
                "Sistema de pedidos online y POS",
                "Gestión de clientes",
                "Upload de archivos",
                "Notificaciones en tiempo real"
            },
            "endpoints", Map.of(
                "auth", "/api/v1/auth/**",
                "products", "/api/v1/productos/**",
                "categories", "/api/v1/categorias/**",
                "orders", "/api/v1/pedidos/**",
                "clients", "/api/v1/clientes/**",
                "admin", "/api/v1/admin/**"
            )
        );

        return ResponseEntity.ok(
            MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Información de API v1")
                .data(v1Info)
                .build()
        );
    }
}
