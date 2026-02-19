package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.ClienteDetalleDto;
import com.eduardo.ecommerce.model.dto.ClienteDto;
import com.eduardo.ecommerce.model.dto.ClienteOnlineStatsSummaryDto;
import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IClienteService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

/**
 * Controlador dedicado exclusivamente a la gestión de clientes ONLINE
 * Endpoint base: /api/v1/admin/clientes-online
 */
@RestController
@RequestMapping("/api/v1/admin/clientes-online")
public class ClienteOnlineController {

    private static final Logger log = LoggerFactory.getLogger(ClienteOnlineController.class);
    private final IClienteService clienteService;

    public ClienteOnlineController(IClienteService clienteService) {
        this.clienteService = clienteService;
    }

    /**
     * GET /api/v1/admin/clientes-online
     * Listar solo clientes ONLINE
     * * CONFIGURACIÓN DE PAGINACIÓN:
     * @PageableDefault asegura que si el frontend NO envía parámetros,
     * se usen: página 0, tamaño 10 y orden descendente por ID.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> showAllOnline(
            @PageableDefault(page = 0, size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(required = false) String filter
    ) {
        // ESTE LOG TE CONFIRMARÁ EN LA CONSOLA SI REALMENTE ESTÁ USANDO 10
        log.info("DEBUG PAGINACION -> Solicitando: Pagina={}, Tamaño={}", pageable.getPageNumber(), pageable.getPageSize());
        log.debug("Filtros: searchTerm='{}', filter='{}'", searchTerm, filter);

        // Llamada al servicio forzando el canal ONLINE
        Page<ClienteDto> clientesPage = clienteService.listAll(pageable, searchTerm, "ONLINE", filter);

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Página de clientes ONLINE obtenida correctamente")
                        .data(clientesPage)
                        .build()
        );
    }

    /**
     * GET /api/v1/admin/clientes-online/{id}
     * Obtener un cliente ONLINE por ID
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> showById(@PathVariable Integer id) {
        ClienteDto responseDto = clienteService.findById(id);

        // Validar que sea ONLINE
        if (!"ONLINE".equals(responseDto.getRegistrationChannel())) {
            throw new BadRequestException("El cliente solicitado no es de tipo ONLINE");
        }

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Cliente ONLINE encontrado")
                        .data(responseDto)
                        .build()
        );
    }

    /**
     * GET /api/v1/admin/clientes-online/{id}/detalle
     * Obtener detalle completo de un cliente ONLINE
     */
    @GetMapping("/{id}/detalle")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MensajeResponse> showDetalleById(@PathVariable Integer id) {
        ClienteDetalleDto detalleDto = clienteService.findDetalleById(id);

        // Validar que sea ONLINE
        if (!"ONLINE".equals(detalleDto.getRegistrationChannel())) {
            throw new BadRequestException("El cliente solicitado no es de tipo ONLINE");
        }

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Detalle del cliente ONLINE obtenido correctamente")
                        .data(detalleDto)
                        .build()
        );
    }

    /**
     * PUT /api/v1/admin/clientes-online/{id}
     * Actualizar cliente ONLINE
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MensajeResponse> update(
            @RequestBody @Valid ClienteDto clienteDto,
            @PathVariable Integer id
    ) {
        try {
            if (!clienteService.existsById(id)) {
                throw new ResourceNotFoundException("cliente", "id", id);
            }

            clienteDto.setId(id);
            ClienteDto responseDto = clienteService.save(clienteDto);

            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .timestamp(new Date())
                            .status(HttpStatus.OK.value())
                            .success(true)
                            .message("Cliente ONLINE actualizado correctamente")
                            .data(responseDto)
                            .build()
            );

        } catch (DataAccessException ex) {
            log.error("Error de acceso a datos al actualizar cliente ONLINE id={}: {}", id, ex.getMessage(), ex);
            throw new BadRequestException("Error al actualizar el cliente: " + ex.getMessage());
        }
    }

    /**
     * DELETE /api/v1/admin/clientes-online/{id}
     * Eliminar cliente ONLINE
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MensajeResponse> delete(@PathVariable Integer id) {
        try {
            Cliente cliente = clienteService.findEntityById(id);

            if (!cliente.isOnlineClient()) {
                throw new BadRequestException("El cliente no es de tipo ONLINE");
            }

            clienteService.delete(cliente);

            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .timestamp(new Date())
                            .status(HttpStatus.OK.value())
                            .success(true)
                            .message("Cliente ONLINE eliminado correctamente")
                            .data(null)
                            .build()
            );

        } catch (DataAccessException ex) {
            log.error("Error de acceso a datos al eliminar cliente ONLINE id={}: {}", id, ex.getMessage(), ex);
            throw new BadRequestException("Error al eliminar el cliente: " + ex.getMessage());
        }
    }

    /**
     * PATCH /api/v1/admin/clientes-online/{id}/status
     * Cambiar estado del usuario asociado (activar/desactivar)
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> changeStatus(
            @PathVariable Integer id,
            @RequestParam(name = "enable", required = false) Boolean enable
    ) {
        try {
            if (enable == null) {
                Cliente cliente = clienteService.findEntityById(id);
                if (cliente == null || cliente.getUsuario() == null) {
                    throw new ResourceNotFoundException("cliente/usuario", "id", id);
                }
                Boolean current = cliente.getUsuario().getEnabled();
                enable = (current == null) ? Boolean.TRUE : !current;
            }

            ClienteDto updated = clienteService.toggleStatus(id, enable);

            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .timestamp(new Date())
                            .status(HttpStatus.OK.value())
                            .success(true)
                            .message(enable ? "Usuario activado correctamente" : "Usuario suspendido correctamente")
                            .data(updated)
                            .build()
            );

        } catch (ResourceNotFoundException | BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Error cambiando estado cliente ONLINE id={}, enable={}", id, enable, ex);
            throw new BadRequestException("Error al actualizar el estado del cliente: " + ex.getMessage());
        }
    }

    /**
     * GET /api/v1/admin/clientes-online/stats-summary
     * Estadísticas de clientes ONLINE
     */
    @GetMapping("/stats-summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> getStatsSummary() {
        ClienteOnlineStatsSummaryDto statsDto = clienteService.getOnlineStatsSummary();

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Estadísticas de clientes ONLINE obtenidas correctamente")
                        .data(statsDto)
                        .build()
        );
    }
}