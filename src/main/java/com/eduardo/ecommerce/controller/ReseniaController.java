package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.ReseniaDto;
import com.eduardo.ecommerce.model.dto.ReseniaResponseDto;
import com.eduardo.ecommerce.model.entity.Resenia;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.security.SecurityUtils;
import com.eduardo.ecommerce.service.IReseniaService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

/**
 * ✅ MEDIO-002 FIX: ReseniaController refactorizado para usar SecurityUtils
 * ✅ MEDIO-007 FIX: Logging estructurado agregado
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/productos/{productoId}/resenias")
public class ReseniaController {

    private final IReseniaService reseniaService;
    private final SecurityUtils securityUtils; // ✅ MEDIO-002 FIX: Reemplaza ClienteRepository

    public ReseniaController(IReseniaService reseniaService, SecurityUtils securityUtils) {
        this.reseniaService = reseniaService;
        this.securityUtils = securityUtils; // ✅ MEDIO-002 FIX
    }

    // Endpoint público - Obtener todas las reseñas de un producto
    @GetMapping
    public ResponseEntity<MensajeResponse> showAll(
            @PathVariable Integer productoId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "fecha") String sortBy
    ) {
        log.info("GET /api/v1/productos/{}/resenias - page: {}, size: {}, sortBy: {}",
                productoId, page, size, sortBy);

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).descending());

        Page<ReseniaResponseDto> reseniasPage = reseniaService.listByProductoId(productoId, pageable);

        log.debug("Reseñas encontradas para producto {}: {} elementos en página {}/{}",
                productoId, reseniasPage.getNumberOfElements(), page + 1, reseniasPage.getTotalPages());

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Página de reseñas obtenida correctamente")
                .data(reseniasPage)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // ✅ MEDIO-002 FIX: Crear una nueva reseña (solo usuarios autenticados)
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<MensajeResponse> create(@PathVariable Integer productoId,
                                                  @RequestBody @Valid ReseniaDto reseniaDto,
                                                  Authentication authentication) {
        try {
            Integer clienteId = securityUtils.getClienteIdFromAuth(authentication); // ✅ MEDIO-002 FIX

            log.info("POST /api/v1/productos/{}/resenias - Cliente {} creando reseña - Calificación: {}",
                    productoId, clienteId, reseniaDto.getCalificacion());

            reseniaDto.setProductoId(productoId);

            ReseniaDto responseDto = reseniaService.save(reseniaDto, clienteId);

            log.info("Reseña creada exitosamente: id={}, producto={}, cliente={}, calificación={}",
                    responseDto.getId(), productoId, clienteId, responseDto.getCalificacion());

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.CREATED.value())
                    .success(true)
                    .message("Reseña guardada correctamente")
                    .data(responseDto)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (DataAccessException ex) {
            log.error("Error al crear reseña para producto {} - cliente {}: {}",
                    productoId, securityUtils.getClienteIdFromAuth(authentication), ex.getMessage());
            throw new BadRequestException("Error al guardar la reseña: " + ex.getMessage());
        }
    }

    // Obtener una reseña por ID
    @GetMapping("/{id}")
    public ResponseEntity<MensajeResponse> showById(@PathVariable Integer productoId, @PathVariable Integer id) {

        ReseniaDto responseDto = reseniaService.findById(id);

        if (!responseDto.getProductoId().equals(productoId)) {
            throw new BadRequestException("La reseña no pertenece a este producto");
        }

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Reseña encontrada")
                .data(responseDto)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // Eliminar una reseña (solo el autor o admin)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'SUPER_ADMIN')")
    public ResponseEntity<MensajeResponse> delete(@PathVariable Integer productoId,
                                                  @PathVariable Integer id,
                                                  Authentication authentication) {
        try {
            // Obtenemos la ENTIDAD para el borrado y verificación
            Resenia resenia = reseniaService.findEntityById(id);

            if (!resenia.getProducto().getId().equals(productoId)) {
                throw new BadRequestException("La reseña no pertenece a este producto");
            }

            // --- Lógica de Autorización usando SecurityUtils ---
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

            if (!isAdmin) {
                Integer clienteAuthId = securityUtils.getClienteIdFromAuth(authentication);

                if (!resenia.getCliente().getId().equals(clienteAuthId)) {
                    return new ResponseEntity<>(MensajeResponse.builder()
                            .success(false)
                            .message("No tienes permiso para eliminar esta reseña")
                            .build(), HttpStatus.FORBIDDEN);
                }
            }
            // ------------------------------------

            reseniaService.delete(resenia);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Reseña eliminada correctamente")
                    .data(null)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar la reseña: " + ex.getMessage());
        }
    }
    // ✅ MEDIO-002 FIX: Método duplicado eliminado - ahora usa SecurityUtils
}