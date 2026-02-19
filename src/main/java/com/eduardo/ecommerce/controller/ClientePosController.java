package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.model.dto.*;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.IClientePosService;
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
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

/**
 * Controlador REST para gestión de clientes POS
 * Incluye filtros avanzados: categoría, estado, frecuente, datos fiscales, fecha
 */
@RestController
@RequestMapping("/api/v1/admin/pos/clientes")
public class ClientePosController {

    private static final Logger log = LoggerFactory.getLogger(ClientePosController.class);
    private final IClientePosService clientePosService;

    public ClientePosController(IClientePosService clientePosService) {
        this.clientePosService = clientePosService;
    }

    // =======================================================================
    // 1. REGISTRO
    // =======================================================================
    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MensajeResponse> registerPosClient(
            @Valid @RequestBody ClientePosRegistrationDto registrationDto,
            Authentication authentication
    ) {
        try {
            String creadoPor = authentication != null ? authentication.getName() : "SYSTEM";
            log.info("Registrando cliente POS: {}", registrationDto.getNombre());

            ClientePosDto nuevoCliente = clientePosService.registerPosClient(registrationDto, creadoPor);

            return new ResponseEntity<>(
                    MensajeResponse.builder()
                            .timestamp(new Date())
                            .status(HttpStatus.CREATED.value())
                            .success(true)
                            .message("Cliente POS registrado exitosamente")
                            .data(nuevoCliente)
                            .build(),
                    HttpStatus.CREATED
            );
        } catch (DataAccessException ex) {
            log.error("Error BD registro POS: {}", ex.getMessage());
            throw new BadRequestException("Error al registrar cliente: " + ex.getMessage());
        }
    }

    // =======================================================================
    // 2. LISTADO CON FILTROS AVANZADOS
    // =======================================================================
    /**
     * GET /api/v1/admin/pos/clientes
     *
     * Lista clientes POS con filtros avanzados combinables:
     * - searchTerm: Búsqueda por nombre, apellido, teléfono, RFC, razón social
     * - dateFilter: Filtro por fecha (HOY, SEMANA, MES)
     * - categoriaId: Filtro por categoría de cliente
     * - activo: Filtro por estado activo/inactivo (true/false)
     * - frecuente: Filtro por clientes frecuentes (true/false)
     * - datosFiscales: Filtro por clientes con/sin datos fiscales (true/false)
     *
     * Todos los filtros son opcionales y combinables
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> listAllPos(
            @PageableDefault(page = 0, size = 10, sort = "fechaRegistro", direction = Sort.Direction.DESC)
            Pageable pageable,

            @RequestParam(required = false, name = "searchTerm")
            String searchTerm,

            @RequestParam(required = false, name = "filter")
            String dateFilter,

            @RequestParam(required = false, name = "categoriaId")
            Integer categoriaId,

            @RequestParam(required = false, name = "activo")
            Boolean activo,

            @RequestParam(required = false, name = "frecuente")
            Boolean frecuente,

            @RequestParam(required = false, name = "datosFiscales")
            Boolean datosFiscales
    ) {
        log.debug("Listando clientes POS - Búsqueda: {}, Fecha: {}, Categoría: {}, Activo: {}, Frecuente: {}, DatosFiscales: {}",
                searchTerm, dateFilter, categoriaId, activo, frecuente, datosFiscales);

        Page<ClientePosDto> clientesPage = clientePosService.listAllPos(
                pageable,
                searchTerm,
                dateFilter,
                categoriaId,
                activo,
                frecuente,
                datosFiscales
        );

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Listado obtenido exitosamente")
                        .data(clientesPage)
                        .build()
        );
    }

    // =======================================================================
    // 3. DETALLES
    // =======================================================================
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> getById(@PathVariable Integer id) {
        log.debug("Obteniendo cliente POS id: {}", id);
        ClientePosDetalleDto detalleDto = clientePosService.findPosDetalleById(id);

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Cliente encontrado")
                        .data(detalleDto)
                        .build()
        );
    }

    @GetMapping("/{id}/detalle")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> getDetalleById(@PathVariable Integer id) {
        log.debug("Obteniendo detalle completo cliente POS id: {}", id);
        ClientePosDetalleDto detalleDto = clientePosService.findPosDetalleById(id);

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Detalle completo obtenido")
                        .data(detalleDto)
                        .build()
        );
    }

    // =======================================================================
    // 4. ACTUALIZACIÓN
    // =======================================================================
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MensajeResponse> updatePosClient(
            @PathVariable Integer id,
            @Valid @RequestBody ClientePosUpdateDto updateDto,
            Authentication authentication
    ) {
        String actualizadoPor = authentication != null ? authentication.getName() : "SYSTEM";
        log.info("Actualizando cliente POS id: {} por usuario: {}", id, actualizadoPor);

        ClientePosDto clienteActualizado = clientePosService.updatePosClient(id, updateDto, actualizadoPor);

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Cliente actualizado exitosamente")
                        .data(clienteActualizado)
                        .build()
        );
    }

    // =======================================================================
    // 5. ELIMINACIÓN (HARD DELETE - SOLO SI NO TIENE VENTAS)
    // =======================================================================
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MensajeResponse> deletePosClient(@PathVariable Integer id) {
        log.warn("Eliminando físicamente cliente POS id: {}", id);
        clientePosService.deletePosClient(id);

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Cliente eliminado permanentemente")
                        .data(null)
                        .build()
        );
    }

    // =======================================================================
    // 6. TOGGLE CLIENTE FRECUENTE
    // =======================================================================
    @PatchMapping("/{id}/frecuente")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> toggleFrecuente(
            @PathVariable Integer id,
            @RequestParam(name = "esFrecuente") Boolean esFrecuente
    ) {
        log.info("Cambiando estado frecuente cliente id={} a: {}", id, esFrecuente);
        ClientePosDto clienteActualizado = clientePosService.toggleClienteFrecuente(id, esFrecuente);

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message(esFrecuente ? "Marcado como frecuente" : "Desmarcado como frecuente")
                        .data(clienteActualizado)
                        .build()
        );
    }

    // =======================================================================
    // 7. TOGGLE CLIENTE ACTIVO (BORRADO LÓGICO)
    // =======================================================================
    @PatchMapping("/{id}/activo")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> toggleActivo(
            @PathVariable Integer id,
            @RequestParam(name = "activo") Boolean activo
    ) {
        log.info("Cambiando estado activo cliente id={} a: {}", id, activo);
        ClientePosDto updated = clientePosService.toggleClienteActivo(id, activo);

        String msg = activo ? "Cliente reactivado exitosamente" : "Cliente desactivado exitosamente";

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message(msg)
                        .data(updated)
                        .build()
        );
    }

    // =======================================================================
    // 8. ESTADÍSTICAS
    // =======================================================================
    @GetMapping("/stats-summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> getStatsSummary() {
        log.debug("Obteniendo estadísticas del dashboard POS");
        ClientePosStatsSummaryDto statsDto = clientePosService.getPosStatsSummary();

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Estadísticas obtenidas exitosamente")
                        .data(statsDto)
                        .build()
        );
    }

    // =======================================================================
    // 9. GESTIÓN DE CATEGORÍAS
    // =======================================================================

    /**
     * GET /api/v1/admin/pos/clientes/categorias
     * Obtener catálogo de categorías para llenar el SELECT del frontend
     */
    @GetMapping("/categorias")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> getCategorias() {
        log.debug("Obteniendo catálogo de categorías de clientes");
        List<CategoriaClienteDto> categorias = clientePosService.getAllCategorias();

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Categorías obtenidas exitosamente")
                        .data(categorias)
                        .build()
        );
    }

    /**
     * POST /api/v1/admin/pos/clientes/categorias/asignacion-masiva
     * Asignar una categoría a múltiples clientes a la vez
     * Reemplaza la categoría anterior de cada cliente
     */
    @PostMapping("/categorias/asignacion-masiva")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> bulkAssignCategories(
            @RequestBody BulkCategoryAssignmentDto dto
    ) {
        log.info("Asignación masiva de categoría {} a {} clientes",
                dto.getCategoriaId(), dto.getClienteIds().size());

        clientePosService.assignCategoryToClients(dto.getClienteIds(), dto.getCategoriaId());

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message("Categoría asignada correctamente a " + dto.getClienteIds().size() + " cliente(s)")
                        .build()
        );
    }

    // =======================================================================
    // 10. OPERACIONES MASIVAS
    // =======================================================================

    /**
     * POST /api/v1/admin/pos/clientes/activo/bulk
     * Activar o Desactivar múltiples clientes a la vez
     */
    @PostMapping("/activo/bulk")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER')")
    public ResponseEntity<MensajeResponse> bulkToggleActivo(
            @RequestBody BulkToggleActivoDto dto
    ) {
        log.info("Toggle masivo de {} clientes a estado: {}",
                dto.getClienteIds().size(), dto.getActivo());

        clientePosService.bulkToggleClientes(dto.getClienteIds(), dto.getActivo());

        String mensaje = dto.getActivo()
                ? dto.getClienteIds().size() + " cliente(s) activado(s) exitosamente"
                : dto.getClienteIds().size() + " cliente(s) desactivado(s) exitosamente";

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .timestamp(new Date())
                        .status(HttpStatus.OK.value())
                        .success(true)
                        .message(mensaje)
                        .build()
        );
    }
}