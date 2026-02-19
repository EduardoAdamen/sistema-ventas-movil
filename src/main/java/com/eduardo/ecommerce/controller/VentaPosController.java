package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.model.dto.PedidoResponseDto;
import com.eduardo.ecommerce.model.dto.PosRequestDto;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IPedidoService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

/**
 * Controlador para gestión de ventas en punto de venta (POS)
 * Endpoint base: /api/v1/admin/pos/ventas
 */
@RestController
@RequestMapping("/api/v1/admin/pos/ventas")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
public class VentaPosController {

    private static final Logger log = LoggerFactory.getLogger(VentaPosController.class);
    private final IPedidoService pedidoService;

    public VentaPosController(IPedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    /**
     * POST /api/v1/admin/pos/ventas
     * Registrar una nueva venta en punto de venta
     *
     * La dirección es OPCIONAL:
     * - Sin dirección: Cliente se lleva el producto (caso normal)
     * - Con dirección: Se enviará posteriormente
     */
    @PostMapping
    public ResponseEntity<MensajeResponse> registrarVentaPos(
            @Valid @RequestBody PosRequestDto posRequestDto
    ) {
        // ✅ MEDIO-012 FIX: Delegar manejo de excepciones a GlobalExceptionHandler
        try {
            log.info("Registrando venta POS para cliente ID: {}", posRequestDto.getClienteId());

            PedidoResponseDto ventaRegistrada = pedidoService.registrarVentaPos(posRequestDto);

            String mensajeDetalle = posRequestDto.getDireccionId() != null
                    ? "Venta POS registrada exitosamente (con envío a domicilio)"
                    : "Venta POS registrada exitosamente (cliente se lleva el producto)";

            return new ResponseEntity<>(
                    MensajeResponse.builder()
                            .timestamp(new Date())
                            .status(HttpStatus.CREATED.value())
                            .success(true)
                            .message(mensajeDetalle)
                            .data(ventaRegistrada)
                            .build(),
                    HttpStatus.CREATED
            );

        } catch (BadRequestException | DataAccessException ex) {
            // ✅ Re-lanzar excepciones específicas para GlobalExceptionHandler
            log.warn("Error en venta POS: {}", ex.getMessage());
            throw ex;
        }
    }

    /**
     * GET /api/v1/admin/pos/ventas/{id}
     * Obtener detalles de una venta POS específica
     */
    @GetMapping("/{id}")
    public ResponseEntity<MensajeResponse> obtenerVentaPos(@PathVariable Integer id) {
        // ✅ MEDIO-012 FIX: Delegar manejo de excepciones a GlobalExceptionHandler
        PedidoResponseDto venta = pedidoService.findDtoById(id);

        // Validar que sea una venta POS
        if (!"POS".equals(venta.getChannel().name())) {
            throw new BadRequestException("El pedido especificado no es una venta POS");
        }

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Venta POS encontrada")
                        .data(venta)
                        .build()
        );
    }
}