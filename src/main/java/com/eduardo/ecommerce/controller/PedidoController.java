package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.mapper.PedidoMapper;
import com.eduardo.ecommerce.model.dto.PedidoRequestDto;
import com.eduardo.ecommerce.model.dto.PedidoResponseDto;
import com.eduardo.ecommerce.model.entity.PedidoHistorial;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IPedidoService;
import com.eduardo.ecommerce.service.impl.AuditoriaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

@RestController
@RequestMapping("/api/v1")
public class PedidoController {

    private final IPedidoService pedidoService;
    private final AuditoriaService auditoriaService; // ✅ ALTO-012 FIX

    public PedidoController(IPedidoService pedidoService, AuditoriaService auditoriaService) {
        this.pedidoService = pedidoService;
        this.auditoriaService = auditoriaService; // ✅ ALTO-012 FIX
    }

    /**
     * Crear un nuevo pedido (usuario autenticado)
     */
    @PostMapping("/pedidos")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<MensajeResponse> create(@RequestBody @Valid PedidoRequestDto pedidoRequestDto,
                                                  Authentication authentication) {
        PedidoResponseDto responseDto = pedidoService.crearPedido(authentication, pedidoRequestDto);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.CREATED.value())
                .success(true)
                .message("Pedido creado y procesado correctamente")
                .data(responseDto)
                .build();

        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Obtener pedidos del usuario autenticado (Historial)
     */
    @GetMapping("/pedidos")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<MensajeResponse> getMyOrders(Pageable pageable, Authentication authentication) {
        Page<PedidoResponseDto> pedidosDtoPage = pedidoService.listByClienteAuth(authentication, pageable);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Historial de pedidos obtenido correctamente")
                .data(pedidosDtoPage)
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * Obtener un pedido específico del usuario
     */
    @GetMapping("/pedidos/{id}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<MensajeResponse> getMyOrderById(@PathVariable Integer id, Authentication authentication) {
        PedidoResponseDto responseDto = pedidoService.findDtoByIdAndAuth(id, authentication);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Detalle de pedido encontrado")
                .data(responseDto)
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * ADMIN - Obtener todos los pedidos (Listado General)
     * CORREGIDO: Se añade el parámetro 'channel'.
     */
    @GetMapping("/admin/pedidos")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> getAllOrders(
            Pageable pageable,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String channel // <-- CORRECCIÓN CLAVE: CUARTO ARGUMENTO
    ) {
        // La firma del servicio ahora coincide con 4 argumentos
        Page<PedidoResponseDto> pedidosDtoPage = pedidoService.listAll(pageable, searchTerm, status, channel);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Página de pedidos obtenida correctamente")
                .data(pedidosDtoPage)
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * ADMIN - Obtener un pedido por ID
     */
    @GetMapping("/admin/pedidos/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> getOrderById(@PathVariable Integer id) {
        PedidoResponseDto responseDto = PedidoMapper.toDto(pedidoService.findById(id));

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Pedido encontrado por ID")
                .data(responseDto)
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * ✅ ALTO-012 FIX: ADMIN - Actualizar estado de un pedido con auditoría completa
     */
    @PatchMapping("/admin/pedidos/{id}/estado")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> updateOrderStatus(@PathVariable Integer id,
                                                              @RequestParam String estado,
                                                              Authentication authentication,
                                                              jakarta.servlet.http.HttpServletRequest request) {
        // ✅ ALTO-012 FIX: Usar método con auditoría completa
        PedidoResponseDto responseDto = pedidoService.actualizarEstado(id, estado, authentication, request);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Estado del pedido actualizado correctamente")
                .data(responseDto)
                .build();

        return ResponseEntity.ok(response);
    }

    /**
     * ✅ ALTO-012 FIX: ADMIN - Obtener historial de auditoría de un pedido
     */
    @GetMapping("/admin/pedidos/{id}/historial")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> getPedidoHistorial(@PathVariable Integer id) {
        // Verificar que el pedido existe
        pedidoService.findById(id);

        // Obtener historial de auditoría
        var historial = auditoriaService.obtenerHistorial(id);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Historial de auditoría del pedido obtenido correctamente")
                .data(historial)
                .build();

        return ResponseEntity.ok(response);
    }
}
