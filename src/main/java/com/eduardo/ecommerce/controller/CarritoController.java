package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.CarritoDto;
import com.eduardo.ecommerce.model.dto.ItemCarritoDto;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.security.SecurityUtils;
import com.eduardo.ecommerce.service.ICarritoService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

/**
 * ✅ MEDIO-002 FIX: CarritoController refactorizado para usar SecurityUtils
 * ✅ MEDIO-007 FIX: Logging estructurado agregado
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/carrito")
@PreAuthorize("hasRole('USER')")
public class CarritoController {

    private final ICarritoService carritoService;
    private final SecurityUtils securityUtils; // ✅ MEDIO-002 FIX: Reemplaza ClienteRepository

    public CarritoController(ICarritoService carritoService, SecurityUtils securityUtils) {
        this.carritoService = carritoService;
        this.securityUtils = securityUtils; // ✅ MEDIO-002 FIX
    }

    // ✅ MEDIO-002 FIX: Obtener el carrito del usuario autenticado
    @GetMapping
    public ResponseEntity<MensajeResponse> getCarrito(Authentication authentication) {
        Integer clienteId = securityUtils.getClienteIdFromAuth(authentication); // ✅ MEDIO-002 FIX
        log.info("GET /api/v1/carrito - Cliente {} consultando carrito", clienteId);

        CarritoDto carritoDto = carritoService.getOrCreateCarritoByClienteId(clienteId);

        log.debug("Carrito obtenido: clienteId={}, items={}, total={}",
                clienteId, carritoDto.getItems().size(), carritoDto.getTotal());

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Carrito obtenido correctamente")
                .data(carritoDto)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // ✅ MEDIO-002 FIX: Agregar un item al carrito
    @PostMapping("/items")
    public ResponseEntity<MensajeResponse> addItem(@RequestBody @Valid ItemCarritoDto itemDto,
                                                   Authentication authentication) {
        Integer clienteId = securityUtils.getClienteIdFromAuth(authentication); // ✅ MEDIO-002 FIX
        log.info("POST /api/v1/carrito/items - Cliente {} agregando item: productoId={}, cantidad={}",
                clienteId, itemDto.getProductoId(), itemDto.getCantidad());

        try {
            // CORRECCIÓN: Capturamos el DTO actualizado del servicio
            CarritoDto carritoDto = carritoService.addItemToCarrito(clienteId, itemDto);

            log.info("Item agregado exitosamente: clienteId={}, productoId={}, nuevos items={}",
                    clienteId, itemDto.getProductoId(), carritoDto.getItems().size());

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.CREATED.value())
                    .success(true)
                    .message("Item agregado al carrito. Carrito actualizado.")
                    .data(carritoDto) // Devolvemos el carrito actualizado
                    .build();

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (DataAccessException ex) {
            log.error("Error al agregar item al carrito: clienteId={}, productoId={}, error={}",
                    clienteId, itemDto.getProductoId(), ex.getMessage());
            throw new BadRequestException("Error al agregar item al carrito: " + ex.getMessage());
        }
    }

    // ✅ MEDIO-002 FIX: Actualizar cantidad de un item
    @PutMapping("/items/{itemId}")
    public ResponseEntity<MensajeResponse> updateItem(@PathVariable Integer itemId,
                                                      @RequestParam Integer cantidad,
                                                      Authentication authentication) {
        try {
            Integer clienteId = securityUtils.getClienteIdFromAuth(authentication); // ✅ MEDIO-002 FIX

            // CORRECCIÓN: Capturamos el DTO actualizado del servicio
            CarritoDto carritoDto = carritoService.updateItemCarrito(clienteId, itemId, cantidad);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Item actualizado correctamente.")
                    .data(carritoDto) // Devolvemos el carrito actualizado
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al actualizar item: " + ex.getMessage());
        }
    }

    // ✅ MEDIO-002 FIX: Eliminar un item del carrito
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<MensajeResponse> removeItem(@PathVariable Integer itemId,
                                                      Authentication authentication) {
        try {
            Integer clienteId = securityUtils.getClienteIdFromAuth(authentication); // ✅ MEDIO-002 FIX
            carritoService.removeItemFromCarrito(clienteId, itemId);

            // OPTIMIZACIÓN: Devolver el nuevo estado del carrito después de la eliminación.
            CarritoDto carritoDto = carritoService.getOrCreateCarritoByClienteId(clienteId);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Item eliminado del carrito correctamente.")
                    .data(carritoDto)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar item: " + ex.getMessage());
        }
    }

    // ✅ MEDIO-002 FIX: Vaciar el carrito
    @DeleteMapping
    public ResponseEntity<MensajeResponse> clearCarrito(Authentication authentication) {
        try {
            Integer clienteId = securityUtils.getClienteIdFromAuth(authentication); // ✅ MEDIO-002 FIX
            carritoService.clearCarrito(clienteId);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Carrito vaciado correctamente")
                    .data(null)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al vaciar el carrito: " + ex.getMessage());
        }
    }
    // ✅ MEDIO-002 FIX: Método duplicado eliminado - ahora usa SecurityUtils
}