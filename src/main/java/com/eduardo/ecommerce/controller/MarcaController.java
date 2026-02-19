package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException; // Necesario para el manejo de 404/400
import com.eduardo.ecommerce.model.dto.MarcaDto;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IMarcaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataAccessException; // Para el manejo de errores en save/delete

import java.util.Date;

@RestController
@RequestMapping("/api/v1/admin/marcas")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
public class MarcaController {

    private final IMarcaService marcaService;

    public MarcaController(IMarcaService marcaService) {
        this.marcaService = marcaService;
    }

    // 1. LISTAR TODOS (PAGINADO)
    @GetMapping
    public ResponseEntity<MensajeResponse> listAll(Pageable pageable) { // Cambiamos el retorno a MensajeResponse
        Page<MarcaDto> marcasPage = marcaService.listAll(pageable); // <-- Devuelve Page<DTO>

        // CRÍTICO: Devolver el objeto Page<T> completo dentro de "data"
        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .message("Página de marcas obtenida correctamente")
                        .data(marcasPage) // <-- Se devuelve el objeto Page completo
                        .success(true)
                        .build()
        );
    }

    // 2. OBTENER UNA MARCA POR ID (NUEVO)
    @GetMapping("/{id}")
    public ResponseEntity<MensajeResponse> findById(@PathVariable Integer id) {
        MarcaDto marcaDto = marcaService.findById(id);

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .status(HttpStatus.OK.value())
                        .message("Marca encontrada")
                        .data(marcaDto)
                        .success(true)
                        .build()
        );
    }

    // 3. CREAR MARCA (POST)
    @PostMapping
    public ResponseEntity<MensajeResponse> create(@RequestBody @Valid MarcaDto marcaDto) {
        try {
            MarcaDto marcaGuardada = marcaService.save(marcaDto);
            return new ResponseEntity<>(
                    MensajeResponse.builder()
                            .status(HttpStatus.CREATED.value())
                            .message("Marca guardada correctamente")
                            .data(marcaGuardada)
                            .success(true)
                            .build(),
                    HttpStatus.CREATED);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al crear la marca: " + ex.getMessage());
        }
    }

    // 4. ACTUALIZAR MARCA (PUT) - COMPLETO
    @PutMapping("/{id}")
    public ResponseEntity<MensajeResponse> update(@PathVariable Integer id, @RequestBody @Valid MarcaDto marcaDto) {
        try {
            MarcaDto marcaActualizada = marcaService.update(id, marcaDto);

            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .status(HttpStatus.OK.value())
                            .message("Marca actualizada correctamente")
                            .data(marcaActualizada)
                            .success(true)
                            .build()
            );
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al actualizar la marca: " + ex.getMessage());
        }
    }

    // 5. ELIMINAR MARCA (DELETE)
    @DeleteMapping("/{id}")
    public ResponseEntity<MensajeResponse> delete(@PathVariable Integer id) {
        try {
            marcaService.delete(id);
            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .success(true)
                            .message("Marca eliminada correctamente")
                            .build()
            );
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar la marca: " + ex.getMessage());
        }
    }
}