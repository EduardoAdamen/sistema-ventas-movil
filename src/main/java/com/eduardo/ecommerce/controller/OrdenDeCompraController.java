package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.OrdenDeCompraDto;
import com.eduardo.ecommerce.model.dto.OrdenDeCompraRequestDto;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IOrdenDeCompraService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class OrdenDeCompraController {

    private final IOrdenDeCompraService ordenDeCompraService;

    @GetMapping("/ordenes-compra")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> getAllOrdenesDeCompra() {
        List<OrdenDeCompraDto> ordenes = ordenDeCompraService.findAll();
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Lista de órdenes de compra obtenida correctamente")
                .data(ordenes)
                .build());
    }

    @GetMapping("/ordenes-compra/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> getOrdenDeCompraById(@PathVariable Integer id) {
        OrdenDeCompraDto orden = ordenDeCompraService.findById(id);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Orden de compra encontrada")
                .data(orden)
                .build());
    }

    @PostMapping("/ordenes-compra")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> createOrdenDeCompra(@RequestBody @Valid OrdenDeCompraRequestDto ordenDeCompraRequestDto) {
        OrdenDeCompraDto orden = ordenDeCompraService.save(ordenDeCompraRequestDto);
        return new ResponseEntity<>(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.CREATED.value())
                .success(true)
                .message("Orden de compra guardada correctamente")
                .data(orden)
                .build(), HttpStatus.CREATED);
    }

    @PutMapping("/ordenes-compra/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> updateOrdenDeCompra(@PathVariable Integer id, @RequestBody @Valid OrdenDeCompraRequestDto ordenDeCompraRequestDto) {
        OrdenDeCompraDto orden = ordenDeCompraService.update(id, ordenDeCompraRequestDto);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Orden de compra actualizada correctamente")
                .data(orden)
                .build());
    }
    
    @DeleteMapping("/ordenes-compra/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> deleteOrdenDeCompra(@PathVariable Integer id) {
        ordenDeCompraService.delete(id);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Orden de compra eliminada correctamente")
                .build());
    }
    
    @PostMapping("/ordenes-compra/{id}/recibir")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> receiveOrder(@PathVariable Integer id) {
        OrdenDeCompraDto orden = ordenDeCompraService.receiveOrder(id);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Orden de compra recibida y stock actualizado")
                .data(orden)
                .build());
    }
}
