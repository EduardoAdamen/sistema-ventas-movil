package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.model.dto.ProductoDto;
import com.eduardo.ecommerce.model.dto.ProductoResponseDto;
import com.eduardo.ecommerce.model.entity.Producto;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IProductoService;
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
import org.springframework.web.bind.annotation.*;

import java.util.Date;

/**
 * ✅ MEDIO-007 FIX: Logging estructurado agregado
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
public class ProductoController {

    private final IProductoService productoService;

    public ProductoController(IProductoService productoService) {
        this.productoService = productoService;
    }

    /**
     * Endpoint Público: Obtener todos los productos o filtrar por categoría.
     */
    @GetMapping("/productos")
    public ResponseEntity<MensajeResponse> showAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(required = false) Integer categoriaId
    ) {
        log.info("GET /api/v1/productos - page: {}, size: {}, sortBy: {}, categoriaId: {}",
                page, size, sortBy, categoriaId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).ascending());

        // CORRECCIÓN: Ambas ramas devuelven Page<ProductoResponseDto>
        Page<ProductoResponseDto> productosPage = (categoriaId != null) ?
                productoService.listByCategoria(categoriaId, pageable) :
                productoService.listAll(pageable);

        log.debug("Productos encontrados: {} elementos en página {}/{}",
                productosPage.getNumberOfElements(), page + 1, productosPage.getTotalPages());

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Página de productos obtenida correctamente")
                .data(productosPage) // Data Page<ProductoResponseDto>
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Endpoint de ADMINISTRACIÓN: Obtener todos los productos paginados.
     * Soluciona el error de ByteBuddyInterceptor al esperar el DTO.
     */
    @GetMapping("/admin/productos")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<MensajeResponse> listAllAdmin(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy
    ) {
        log.info("GET /admin/productos - Administrador consultando productos - page: {}, size: {}, sortBy: {}",
                page, size, sortBy);

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).ascending());

        // La variable recibe Page<ProductoResponseDto>
        Page<ProductoResponseDto> productosPage = productoService.listAll(pageable);

        log.debug("Admin - Productos encontrados: {} elementos en página {}/{}",
                productosPage.getNumberOfElements(), page + 1, productosPage.getTotalPages());

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Página de productos de administración obtenida correctamente")
                .data(productosPage)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }


    /**
     * Endpoint público - Obtener un producto por ID
     * CORREGIDO: Llama a findById (que devuelve DTO)
     */
    @GetMapping("/productos/{id}")
    public ResponseEntity<?> showById(@PathVariable Integer id) {
        log.info("GET /api/v1/productos/{} - Consultando producto", id);

        // El servicio devuelve el DTO de respuesta
        ProductoResponseDto responseDto = productoService.findById(id);

        log.debug("Producto encontrado: id={}, nombre={}, precio={}",
                responseDto.getId(), responseDto.getNombre(), responseDto.getPrecio());

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Producto encontrado")
                .data(responseDto)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // Admin - Crear producto
    @PostMapping("/admin/productos")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<?> create(@RequestBody @Valid ProductoDto productoDto) {
        log.info("POST /admin/productos - Creando producto: nombre='{}'", productoDto.getNombre());

        try {
            // El servicio guarda y devuelve la ENTIDAD para que el mapeo aquí sea completo
            Producto productoGuardado = productoService.save(productoDto);

            log.info("Producto creado exitosamente: id={}, nombre='{}'",
                    productoGuardado.getId(), productoGuardado.getNombre());


            // Usar el DTO de respuesta completo
            ProductoResponseDto responseDto = productoService.findById(productoGuardado.getId());

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.CREATED.value())
                    .success(true)
                    .message("Producto guardado correctamente")
                    .data(responseDto)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (DataAccessException ex) {
            log.error("Error al crear producto '{}': {}", productoDto.getNombre(), ex.getMessage());
            throw new BadRequestException("Error al guardar el producto: " + ex.getMessage());
        }
    }

    // Admin - Actualizar producto
    @PutMapping("/admin/productos/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<?> update(@RequestBody @Valid ProductoDto productoDto, @PathVariable Integer id) {
        log.info("PUT /admin/productos/{} - Actualizando producto: nombre='{}'",
                id, productoDto.getNombre());

        try {
            if (!productoService.existsById(id)) {
                log.warn("Intento de actualizar producto inexistente: id={}", id);
                throw new BadRequestException("Producto no encontrado con id: " + id);
            }

            productoDto.setId(id);
            Producto productoActualizado = productoService.save(productoDto);

            log.info("Producto actualizado exitosamente: id={}, nombre='{}'",
                    id, productoActualizado.getNombre());


            // Usar el DTO de respuesta completo
            ProductoResponseDto responseDto = productoService.findById(productoActualizado.getId());

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Producto actualizado correctamente")
                    .data(responseDto)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (DataAccessException ex) {
            log.error("Error al actualizar producto id={}: {}", id, ex.getMessage());
            throw new BadRequestException("Error al actualizar el producto: " + ex.getMessage());
        }
    }

    // Admin - Eliminar producto
    @DeleteMapping("/admin/productos/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        log.info("DELETE /admin/productos/{} - Eliminando producto", id);

        try {
            // Usamos findEntityById para obtener la entidad necesaria para el método delete(Producto)
            Producto producto = productoService.findEntityById(id);
            productoService.delete(producto);

            log.info("Producto eliminado exitosamente: id={}", id);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Producto eliminado correctamente")
                    .data(null)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (DataAccessException ex) {
            log.error("Error al eliminar producto id={}: {}", id, ex.getMessage());
            throw new BadRequestException("Error al eliminar el producto: " + ex.getMessage());
        }
    }
}