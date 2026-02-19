package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.NotificationStatsDto;
import com.eduardo.ecommerce.service.impl.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/notificaciones")
@RequiredArgsConstructor
@Slf4j
public class NotificacionController {

    private final NotificationService notificationService;

    /**
     * GET /api/v1/notificaciones/estadisticas
     * Retorna contadores nuevos para el usuario autenticado.
     */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER', 'POS_MANAGER')")
    public ResponseEntity<NotificationStatsDto> getNotificationStats(Principal principal) {
        // ✅ MEDIO-012 FIX: Delegar manejo de excepciones a GlobalExceptionHandler
        String username = principal != null ? principal.getName() : "unknown";
        log.debug("GET /notificaciones/estadisticas by {}", username);
        NotificationStatsDto stats = notificationService.getNotificationStatsForUser(username);
        return ResponseEntity.ok(stats);
    }

    /**
     * POST /api/v1/notificaciones/ack/{type}
     * type = clientes | pedidos-online | pedidos-pos
     */
    @PostMapping("/ack/{type}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER', 'POS_MANAGER')")
    public ResponseEntity<Void> ackNotifications(@PathVariable("type") String type, Principal principal) {
        String username = principal != null ? principal.getName() : "unknown";
        // ✅ MEDIO-012 FIX: Delegar manejo de excepciones a GlobalExceptionHandler
        log.info("ACK request type={} by user={}", type, username);

        switch (type.toLowerCase()) {
            case "clientes":
                notificationService.markClientesOnlineAsRead(username);
                break;
            case "pedidos-online":
                notificationService.markPedidosOnlineAsRead(username);
                break;
            case "pedidos-pos":
                notificationService.markPedidosPOSAsRead(username);
                break;
            default:
                log.warn("ACK unknown type='{}' from user={}", type, username);
                return ResponseEntity.badRequest().build();
        }

        log.info("ACK processed type={} user={}", type, username);
        return ResponseEntity.noContent().build();
    }
}
