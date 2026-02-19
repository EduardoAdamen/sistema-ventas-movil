package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.DireccionDto;
import com.eduardo.ecommerce.service.IDireccionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/direcciones") // Ruta simplificada y segura
public class DireccionController {

    private final IDireccionService direccionService;

    public DireccionController(IDireccionService direccionService) {
        this.direccionService = direccionService;
    }

    /**
     * Obtiene todas las direcciones del usuario autenticado.
     */
    @GetMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<DireccionDto>> getAll(Authentication authentication) {
        List<DireccionDto> direccionesDto = direccionService.listByAuth(authentication);
        return ResponseEntity.ok(direccionesDto);
    }

    /**
     * Obtiene una dirección específica por su ID.
     * La capa de servicio se encarga de validar que la dirección pertenece al usuario.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<DireccionDto> getById(@PathVariable Integer id, Authentication authentication) {
        DireccionDto direccionDto = direccionService.findByIdAndAuth(id, authentication);
        return ResponseEntity.ok(direccionDto);
    }

    /**
     * Crea una nueva dirección para el usuario autenticado.
     */
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<DireccionDto> create(@RequestBody @Valid DireccionDto direccionDto, Authentication authentication) {
        DireccionDto direccionGuardada = direccionService.save(direccionDto, authentication);
        return new ResponseEntity<>(direccionGuardada, HttpStatus.CREATED);
    }

    /**
     * Actualiza una dirección existente.
     * La capa de servicio valida la pertenencia antes de actualizar.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<DireccionDto> update(@PathVariable Integer id, @RequestBody @Valid DireccionDto direccionDto, Authentication authentication) {
        // Aseguramos que el ID del path sea el que se use para la actualización
        direccionDto.setId(id);
        DireccionDto direccionActualizada = direccionService.save(direccionDto, authentication);
        return ResponseEntity.ok(direccionActualizada);
    }

    /**
     * Elimina una dirección.
     * La capa de servicio valida la pertenencia antes de eliminar.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<Void> delete(@PathVariable Integer id, Authentication authentication) {
        direccionService.deleteByIdAndAuth(id, authentication);
        return ResponseEntity.noContent().build();
    }
}