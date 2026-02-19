package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.ProveedorDto;
import com.eduardo.ecommerce.model.dto.ProveedorRequestDto;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IProveedorService;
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
public class ProveedorController {

    private final IProveedorService proveedorService;

    @GetMapping("/proveedores")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> getAllProveedores() {
        List<ProveedorDto> proveedores = proveedorService.findAll();
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Lista de proveedores obtenida correctamente")
                .data(proveedores)
                .build());
    }

    @GetMapping("/proveedores/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> getProveedorById(@PathVariable Integer id) {
        ProveedorDto proveedor = proveedorService.findById(id);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Proveedor encontrado")
                .data(proveedor)
                .build());
    }

    @PostMapping("/proveedores")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> createProveedor(@RequestBody @Valid ProveedorRequestDto proveedorRequestDto) {
        ProveedorDto proveedor = proveedorService.save(proveedorRequestDto);
        return new ResponseEntity<>(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.CREATED.value())
                .success(true)
                .message("Proveedor guardado correctamente")
                .data(proveedor)
                .build(), HttpStatus.CREATED);
    }

    @PutMapping("/proveedores/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> updateProveedor(@PathVariable Integer id, @RequestBody @Valid ProveedorRequestDto proveedorRequestDto) {
        ProveedorDto proveedor = proveedorService.update(id, proveedorRequestDto);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Proveedor actualizado correctamente")
                .data(proveedor)
                .build());
    }

    @DeleteMapping("/proveedores/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> deleteProveedor(@PathVariable Integer id) {
        proveedorService.delete(id);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Proveedor eliminado correctamente")
                .build());
    }
}
