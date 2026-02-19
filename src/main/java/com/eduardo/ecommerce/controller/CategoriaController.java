package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.annotation.DeprecatedEndpoint;
import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.CategoriaDto;
import com.eduardo.ecommerce.model.dto.CategoriaOptionDto;
import com.eduardo.ecommerce.model.entity.Categoria;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.ICategoriaService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

/**
 * ✅ MEDIO-007 FIX: Logging estructurado agregado
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
public class CategoriaController {

    private final ICategoriaService categoriaService;

    public CategoriaController(ICategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    // --- ENDPOINTS PÚBLICOS ---

    // ✅ ALTO-008 FIX: Endpoint limitado para evitar OutOfMemory + deprecación
    // ✅ MEDIO-013 FIX: Uso de anotación @DeprecatedEndpoint para manejo centralizado
    @DeprecatedEndpoint(
        since = "2026-02",
        sunsetDate = "Sat, 01 Aug 2026 00:00:00 GMT",
        successor = "/api/v1/categorias",
        message = "Use GET /api/v1/categorias with pagination instead of /categorias/all"
    )
    @GetMapping("/categorias/all")
    public ResponseEntity<List<CategoriaDto>> showAllList(
            @RequestParam(defaultValue = "100") int limit) {

        // ✅ Validar límite máximo de seguridad
        if (limit > 1000) {
            limit = 1000;
        }

        List<CategoriaDto> categorias = categoriaService.listAll(limit);

        // ✅ MEDIO-013 FIX: Headers de deprecación ahora manejados por ApiVersionInterceptor
        return ResponseEntity.ok()
                .header("X-Limit-Applied", String.valueOf(limit))
                .body(categorias);
    }

    // ✅ ALTO-008 FIX: Endpoint ligero para selectores/dropdowns (recomendado)
    @GetMapping("/categorias/options")
    public ResponseEntity<List<CategoriaOptionDto>> getOptions() {
        List<CategoriaOptionDto> options = categoriaService.listOptions();

        return ResponseEntity.ok()
                .header("X-Optimized", "true")
                .header("X-Response-Type", "lightweight")
                .body(options);
    }

    @GetMapping("/categorias")
    public ResponseEntity<MensajeResponse> showAll(Pageable pageable) {
        Page<CategoriaDto> categoriasPage = categoriaService.listAll(pageable);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Página de categorías obtenida correctamente")
                .data(categoriasPage)
                .build());
    }

    @GetMapping("/categorias/{id}")
    public ResponseEntity<MensajeResponse> showById(@PathVariable Integer id) {
        CategoriaDto responseDto = categoriaService.findById(id);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Categoría encontrada")
                .data(responseDto)
                .build());
    }

    // --- ENDPOINTS DE ADMINISTRACIÓN ---

    @GetMapping("/admin/categorias")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> listAllAdmin(Pageable pageable) {
        // CORRECCIÓN: Llama al mismo método de servicio que el endpoint público
        Page<CategoriaDto> categoriasPage = categoriaService.listAll(pageable);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Página de categorías de administración obtenida correctamente")
                .data(categoriasPage)
                .build());
    }

    @GetMapping("/admin/categorias/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> showByIdAdmin(@PathVariable Integer id) {
        CategoriaDto responseDto = categoriaService.findById(id);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Categoría de administración encontrada")
                .data(responseDto)
                .build());
    }

    @PostMapping("/admin/categorias")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> create(@RequestBody @Valid CategoriaDto categoriaDto) {
        categoriaDto.setId(null); // Asegurarse de que es una creación
        CategoriaDto responseDto = categoriaService.save(categoriaDto);
        return new ResponseEntity<>(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.CREATED.value())
                .success(true)
                .message("Categoría guardada correctamente")
                .data(responseDto)
                .build(), HttpStatus.CREATED);
    }

    @PutMapping("/admin/categorias/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> update(@RequestBody @Valid CategoriaDto categoriaDto, @PathVariable Integer id) {
        if (!categoriaService.existsById(id)) {
            throw new ResourceNotFoundException("categoría", "id", id);
        }
        categoriaDto.setId(id);
        CategoriaDto responseDto = categoriaService.save(categoriaDto);
        return ResponseEntity.ok(MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Categoría actualizada correctamente")
                .data(responseDto)
                .build());
    }

    @DeleteMapping("/admin/categorias/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> delete(@PathVariable Integer id) {
        try {
            Categoria categoriaToDelete = categoriaService.findEntityById(id);
            categoriaService.delete(categoriaToDelete);
            return ResponseEntity.ok(MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Categoría eliminada correctamente")
                    .build());
        } catch (DataAccessException ex) {
            throw new BadRequestException("No se puede eliminar la categoría porque tiene productos asociados.");
        }
    }
}
