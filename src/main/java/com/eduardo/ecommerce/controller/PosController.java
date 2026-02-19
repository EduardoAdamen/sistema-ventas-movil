package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.PosRequestDto;
import com.eduardo.ecommerce.model.dto.PedidoResponseDto;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IPedidoService; // Reutilizamos el servicio PedidoServiceImpl
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

@RestController
@RequestMapping("/api/v1/admin/pos")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
public class PosController {

    private final IPedidoService pedidoService;

    public PosController(IPedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    /**
     * Endpoint para registrar una venta física (POS) a un cliente.
     * La lógica maneja la asignación al Cliente Invitado (ID 1) si no se especifica clienteId.
     * POST /api/v1/admin/pos/venta
     */
    @PostMapping("/venta")
    public ResponseEntity<MensajeResponse> registrarVenta(@RequestBody @Valid PosRequestDto posRequestDto) {
        // Usa el método que ya implementamos en PedidoServiceImpl
        PedidoResponseDto responseDto = pedidoService.registrarVentaPos(posRequestDto);

        return new ResponseEntity<>(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.CREATED.value())
                        .success(true)
                        .message("Venta física registrada exitosamente.")
                        .data(responseDto)
                        .build(),
                HttpStatus.CREATED
        );
    }
}
