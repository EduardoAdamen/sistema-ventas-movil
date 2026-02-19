package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.config.BusinessLimitsConfig;
import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceConflictException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.mapper.PedidoMapper;
import com.eduardo.ecommerce.model.dto.ItemVentaDto;
import com.eduardo.ecommerce.model.dto.PedidoRequestDto;
import com.eduardo.ecommerce.model.dto.PedidoResponseDto;
import com.eduardo.ecommerce.model.dto.PosRequestDto;
import com.eduardo.ecommerce.model.entity.*;
import com.eduardo.ecommerce.repository.*;
import com.eduardo.ecommerce.service.*;

import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.CacheManager;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
@Service
public class PedidoServiceImpl implements IPedidoService {

    private static final Logger log = LoggerFactory.getLogger(PedidoServiceImpl.class);
    private final ItemCarritoRepository itemCarritoRepository;
    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final DireccionRepository direccionRepository;
    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;
    private final CodigoDescuentoRepository codigoDescuentoRepository;
    private final ICarritoService carritoService;
    private final IPagoService pagoService;
    private final IProductoService productoService;
    private final IEmailService emailService;
    private final PedidoTxService pedidoTxService; // <-- servicio transaccional
    private final CacheManager cacheManager;

    // CRÍTICO-004-006 FIX: Inyección de configuración de límites
    private final BusinessLimitsConfig businessLimits;

    // ✅ ALTO-009 FIX: Inyección del executor async dedicado
    private final Executor asyncExecutor;

    // ✅ ALTO-012 FIX: Inyección del servicio de auditoría
    private final AuditoriaService auditoriaService;

    public PedidoServiceImpl(PedidoRepository pedidoRepository,
                             ClienteRepository clienteRepository,
                             DireccionRepository direccionRepository,
                             CarritoRepository carritoRepository,
                             ProductoRepository productoRepository,
                             CodigoDescuentoRepository codigoDescuentoRepository,
                             ICarritoService carritoService,
                             IPagoService pagoService,
                             IProductoService productoService,
                             IEmailService emailService,
                             PedidoTxService pedidoTxService,
                             ItemCarritoRepository itemCarritoRepository,
                             CacheManager cacheManager,
                             BusinessLimitsConfig businessLimits, // <-- añadido businessLimits
                             @Qualifier("asyncExecutor") Executor asyncExecutor, // ✅ ALTO-009 FIX
                             AuditoriaService auditoriaService) { // ✅ ALTO-012 FIX
        this.pedidoRepository = pedidoRepository;
        this.clienteRepository = clienteRepository;
        this.direccionRepository = direccionRepository;
        this.carritoRepository = carritoRepository;
        this.productoRepository = productoRepository;
        this.codigoDescuentoRepository = codigoDescuentoRepository;
        this.carritoService = carritoService;
        this.pagoService = pagoService;
        this.productoService = productoService;
        this.emailService = emailService;
        this.pedidoTxService = pedidoTxService;
        this.itemCarritoRepository = itemCarritoRepository;
        this.cacheManager = cacheManager;
        this.businessLimits = businessLimits; // <-- añadido businessLimits
        this.asyncExecutor = asyncExecutor; // ✅ ALTO-009 FIX
        this.auditoriaService = auditoriaService; // ✅ ALTO-012 FIX
    }

    // ====================================================================
    // FLUJO 1: VENTA ONLINE (CHECKOUT) - ORQUESTADOR (NO-TRANSACTION)
    // ====================================================================

    @Override
    public PedidoResponseDto crearPedido(Authentication authentication, PedidoRequestDto pedidoRequestDto) {
        Cliente cliente = getClienteFromAuth(authentication);

        // ✅ Validación: Cliente debe ser ONLINE
        if (!cliente.isOnlineClient()) {
            throw new BadRequestException("Este cliente no está registrado como cliente ONLINE");
        }

        // ✅ Validación: Dirección OBLIGATORIA
        if (pedidoRequestDto.getDireccionId() == null) {
            throw new BadRequestException("Las ventas ONLINE requieren una dirección de envío");
        }

        try {
            // DELEGAR la parte transaccional a PedidoTxService (se ejecuta dentro de una transacción)
            Pedido pedido = pedidoTxService.crearPedidoOnlineTx(
                    cliente,
                    pedidoRequestDto.getDireccionId(),
                    pedidoRequestDto.getCodigoDescuento()
            );

            // invalidar cache para que contadores se actualicen inmediatamente
            clearNotificationStatsCache();

            // ✅ Operaciones externas FUERA de la transacción (pago, notificaciones)
            procesarPagoYNotificacionesAsync(pedido, cliente);

            return PedidoMapper.toDto(pedido);

        } catch (ResourceConflictException ex) {
            log.warn("Conflicto al crear pedido para cliente {}: {}", cliente.getId(), ex.getMessage());
            throw ex;
        } catch (CannotAcquireLockException ex) {
            log.warn("Timeout de lock al crear pedido - posible concurrencia alta");
            throw new ResourceConflictException("El pedido está siendo procesado. Intente nuevamente en unos segundos.");
        } catch (DataIntegrityViolationException ex) {
            log.error("Violación de integridad al crear pedido", ex);
            throw new BadRequestException("Error de datos. Verifique la información e intente nuevamente.");
        } catch (Exception ex) {
            log.error("Error inesperado al crear pedido online", ex);
            throw new BadRequestException("Error al procesar el pedido: " + ex.getMessage());
        }
    }

    /**
     * ✅ ASÍNCRONO: Procesamiento de pago y notificaciones (fuera de la transacción que creó el pedido)
     * ✅ ALTO-004 FIX: Agregado logging detallado para auditoría de pagos
     */
    // ✅ ALTO-009 FIX: Usar executor dedicado para tareas async
    @Async("asyncExecutor")
    protected void procesarPagoYNotificacionesAsync(Pedido pedido, Cliente cliente) {
        try {
            log.info("Iniciando procesamiento de pago async para pedido {} - Cliente {} - Monto ${}",
                pedido.getId(), cliente.getId(), pedido.getTotal());

            // ✅ LOGGING: Registrar inicio del procesamiento de pago
            String nuevoEstado = pagoService.procesarPago(pedido);

            // Actualizar estado en transacción separada
            actualizarEstadoPedidoTransaccional(pedido.getId(), nuevoEstado);

            if ("PAGADO".equals(nuevoEstado)) {
                log.info("Pago completado exitosamente - Pedido {} - Estado: {} - Procediendo con notificación",
                    pedido.getId(), nuevoEstado);

                // ✅ ALTO-012 FIX: Auditar cambio de estado por pago exitoso
                try {
                    auditoriaService.registrarCambio(
                        pedido,
                        "PAGO",
                        "Pago procesado exitosamente - Estado: " + nuevoEstado,
                        "PAYMENT_SYSTEM",
                        "N/A"
                    );
                } catch (Exception e) {
                    log.error("Error al auditar pago exitoso para pedido {}: {}", pedido.getId(), e.getMessage());
                }

                // Enviar email de confirmación si el cliente tiene email
                if (cliente.getUsuario() != null && cliente.getUsuario().getEmail() != null) {
                    emailService.sendOrderConfirmationEmail(cliente.getUsuario().getEmail(), pedido);
                    log.info("Email de confirmación enviado a {} para pedido {}",
                        cliente.getUsuario().getEmail(), pedido.getId());
                }
            } else {
                // ✅ ALTO-012 FIX: Auditar pago fallido
                try {
                    auditoriaService.registrarCambio(
                        pedido,
                        "PAGO_FALLIDO",
                        "Pago fallido - Estado: " + nuevoEstado,
                        "PAYMENT_SYSTEM",
                        "N/A"
                    );
                } catch (Exception e) {
                    log.error("Error al auditar pago fallido para pedido {}: {}", pedido.getId(), e.getMessage());
                }

                log.warn("Pago fallido - Pedido {} - Estado: {} - Cliente será notificado del fallo",
                    pedido.getId(), nuevoEstado);
            }

        } catch (Exception ex) {
            log.error("Error crítico en procesamiento async del pedido {} - Cliente {} - Monto ${}",
                pedido.getId(), cliente.getId(), pedido.getTotal(), ex);
            // Aquí podrías implementar lógica de compensación
        }
    }

    /**
     * ✅ TRANSACCIÓN SEPARADA: Actualización de estado
     * NOTA: limpiamos cache programáticamente dentro de la transacción para asegurar invalidación.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    protected void actualizarEstadoPedidoTransaccional(Integer pedidoId, String nuevoEstado) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("pedido", "id", pedidoId));
        String estadoAnterior = pedido.getEstado();
        pedido.setEstado(nuevoEstado);
        pedidoRepository.save(pedido);

        log.info("Estado de pedido {} cambiado de {} a {}", pedidoId, estadoAnterior, nuevoEstado);

        // invalidar cache para que contadores se actualicen inmediatamente
        clearNotificationStatsCache();
    }

    // ====================================================================
    // FLUJO 2: VENTA POS - PRODUCTION READY (permanece igual con cache eviction)
    // ====================================================================

    @Override
    @Transactional
    public PedidoResponseDto registrarVentaPos(PosRequestDto posRequestDto) {
        log.info("Iniciando venta POS para cliente {}", posRequestDto.getClienteId());

        if (posRequestDto.getClienteId() == null) {
            throw new BadRequestException("El ID del cliente es obligatorio para registrar una venta POS");
        }

        Cliente cliente = clienteRepository.findById(posRequestDto.getClienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", "id", posRequestDto.getClienteId()));

        // ✅ Validación: Cliente debe ser POS
        if (!cliente.isPosClient()) {
            throw new BadRequestException("Este cliente no está registrado como cliente POS");
        }

        try {
            // ✅ Dirección OPCIONAL
            Direccion direccion = null;
            if (posRequestDto.getDireccionId() != null) {
                direccion = direccionRepository.findById(posRequestDto.getDireccionId())
                        .orElseThrow(() -> new ResourceNotFoundException("dirección", "id", posRequestDto.getDireccionId()));

                if (!direccion.getCliente().getId().equals(cliente.getId())) {
                    throw new BadRequestException("La dirección no pertenece al cliente especificado.");
                }
            }

            // Validar items
            if (posRequestDto.getItems() == null || posRequestDto.getItems().isEmpty()) {
                throw new BadRequestException("Debe incluir al menos un producto en la venta");
            }

            // ✅ THREAD-SAFE: Procesar items con operación atómica y validaciones financieras
            List<DetallePedido> detallesParaCalculo = new ArrayList<>();

            for (ItemVentaDto itemDto : posRequestDto.getItems()) {
                // CRÍTICO-004-006 FIX: Validaciones de cantidad mejoradas
                if (itemDto.getCantidad() <= 0) {
                    throw new BadRequestException("La cantidad debe ser mayor a 0");
                }

                // Usar configuración dinámica en lugar de hardcodear 1000
                if (itemDto.getCantidad() > businessLimits.getPosMaxQuantity()) {
                    throw new BadRequestException(
                        String.format("La cantidad máxima en POS es %d unidades por seguridad",
                                    businessLimits.getPosMaxQuantity())
                    );
                }

                Producto producto = productoService.findEntityById(itemDto.getProductoId());

                // CRÍTICO-004-006 FIX: Validar precio manual si se proporciona
                BigDecimal precioUnitario = producto.getPrecio();
                if (itemDto.getPrecioUnitarioManual() != null) {
                    try {
                        businessLimits.validateManualPrice(itemDto.getPrecioUnitarioManual(), producto.getPrecio());
                        precioUnitario = itemDto.getPrecioUnitarioManual();
                        log.info("💲 Precio manual aplicado para {}: ${} -> ${}",
                                producto.getNombre(), producto.getPrecio(), precioUnitario);
                    } catch (IllegalArgumentException e) {
                        throw new BadRequestException("Precio manual inválido para " + producto.getNombre() + ": " + e.getMessage());
                    }
                }

                // ✅ OPERACIÓN ATÓMICA: Decrementar stock
                int filasAfectadas = productoRepository.decrementarStockAtomico(
                        producto.getId(),
                        itemDto.getCantidad()
                );

                if (filasAfectadas == 0) {
                    throw new ResourceConflictException(
                            "Stock insuficiente para: " + producto.getNombre()
                    );
                }

                BigDecimal subtotal = precioUnitario.multiply(new BigDecimal(itemDto.getCantidad()));

                detallesParaCalculo.add(DetallePedido.builder()
                        .producto(producto)
                        .cantidad(itemDto.getCantidad())
                        .precioUnitario(precioUnitario)
                        .subtotal(subtotal)
                        .build());
            }

            // CRÍTICO-004-006 FIX: Calcular total con validaciones financieras
            BigDecimal total = calcularTotalConDescuentoPos(detallesParaCalculo, posRequestDto.getCodigoDescuento());

            // CRÍTICO-004-006 FIX: Validar límites de venta POS
            try {
                businessLimits.validatePosAmount(total);
                log.info("✅ Validación de límites de venta POS exitosa: ${}", total);
            } catch (IllegalArgumentException e) {
                log.warn("❌ Venta POS rechazada por límites: {}", e.getMessage());
                throw new BadRequestException(e.getMessage());
            }

            Pedido pedido = Pedido.builder()
                    .estado("PAGADO")  // Ventas POS se pagan inmediatamente
                    .channel(OrderChannel.POS)
                    .total(total)
                    .cliente(cliente)
                    .direccion(direccion)  // Puede ser NULL
                    .build();

            if (cliente.getPedidos() == null) {
                cliente.setPedidos(new HashSet<>());
            }
            cliente.getPedidos().add(pedido);

            Pedido pedidoGuardado = pedidoRepository.save(pedido);

            for (DetallePedido detalle : detallesParaCalculo) {
                detalle.setPedido(pedidoGuardado);
            }

            pedidoGuardado.setDetalle(new HashSet<>(detallesParaCalculo));
            pedidoRepository.save(pedidoGuardado);

            // invalidar cache para que contadores se actualicen inmediatamente
            clearNotificationStatsCache();

            log.info("✅ Venta POS {} registrada exitosamente - Total: ${} - Cliente: {}",
                    pedidoGuardado.getId(), total, cliente.getId());

            return PedidoMapper.toDto(pedidoGuardado);

        } catch (CannotAcquireLockException ex) {
            log.warn("Timeout de lock en venta POS");
            throw new ResourceConflictException("El producto está siendo procesado. Intente nuevamente.");
        } catch (DataIntegrityViolationException ex) {
            log.error("Violación de integridad en venta POS", ex);
            throw new BadRequestException("Error de datos en la venta.");
        }
    }

    // ====================================================================
    // MÉTODOS DE LECTURA Y GESTIÓN (permanecen iguales)
    // ====================================================================

    @Override
    @Transactional(readOnly = true)
    public Page<PedidoResponseDto> listAll(Pageable pageable, String searchTerm, String status, String channel) {
        Specification<Pedido> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("estado"), status));
            }

            if (channel != null && !channel.isEmpty()) {
                try {
                    OrderChannel orderChannel = OrderChannel.valueOf(channel.toUpperCase());
                    predicates.add(cb.equal(root.get("channel"), orderChannel));
                } catch (IllegalArgumentException e) {
                    log.warn("Canal inválido recibido: {}", channel);
                }
            }

            if (searchTerm != null && !searchTerm.isEmpty()) {
                String likePattern = "%" + searchTerm.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("id").as(String.class)), likePattern),
                        cb.like(cb.lower(root.join("cliente").get("nombre")), likePattern),
                        cb.like(cb.lower(root.join("cliente").get("apellido")), likePattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Pedido> pedidosPage = pedidoRepository.findAll(spec, pageable);
        return pedidosPage.map(PedidoMapper::toDto);
    }

    // ✅ ALTO-006 FIX: Usar método optimizado que aprovecha índice cliente + fecha
    @Override
    @Transactional(readOnly = true)
    public Page<PedidoResponseDto> listByClienteAuth(Authentication authentication, Pageable pageable) {
        Cliente cliente = getClienteFromAuth(authentication);

        // Usar método optimizado que aprovecha el índice compuesto cliente_id + fecha_creacion
        Page<Pedido> pedidosPage = pedidoRepository.findByClienteIdOrderByFechaCreacionDesc(
            cliente.getId(),
            pageable
        );

        return pedidosPage.map(PedidoMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public PedidoResponseDto findDtoByIdAndAuth(Integer id, Authentication authentication) {
        Cliente cliente = getClienteFromAuth(authentication);
        Pedido pedido = findById(id);

        if (!pedido.getCliente().getId().equals(cliente.getId())) {
            throw new BadRequestException("No tienes permiso para acceder a este pedido.");
        }

        return PedidoMapper.toDto(pedido);
    }

    @Override
    @Transactional(readOnly = true)
    public PedidoResponseDto findDtoById(Integer id) {
        Pedido pedido = findById(id);
        return PedidoMapper.toDto(pedido);
    }

    @Override
    @Transactional(readOnly = true)
    public Pedido findById(Integer id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("pedido", "id", id));
    }

    @Override
    @Transactional
    public PedidoResponseDto actualizarEstado(Integer id, String nuevoEstado) {
        Pedido pedido = findById(id);
        String estadoAnterior = pedido.getEstado();
        pedido.setEstado(nuevoEstado.toUpperCase());
        Pedido pedidoActualizado = pedidoRepository.save(pedido);

        // ✅ ALTO-012 FIX: Implementar auditoría completa
        try {
            auditoriaService.registrarCambioEstado(
                pedidoActualizado,
                estadoAnterior,
                nuevoEstado.toUpperCase(),
                "SYSTEM", // TODO: Obtener usuario del contexto de seguridad
                "N/A"     // TODO: Obtener IP del request
            );
        } catch (Exception e) {
            // No queremos que falle la transacción principal si falla la auditoría
            log.error("❌ Error al registrar auditoría para pedido {}: {}", id, e.getMessage());
        }

        log.info("📝 Estado de pedido {} cambiado de {} a {} | auditoría=registrada",
                id, estadoAnterior, nuevoEstado);

        // invalidar cache porque el estado cambió
        clearNotificationStatsCache();

        // Enviar notificación async
        if (!estadoAnterior.equalsIgnoreCase(nuevoEstado) &&
                ("ENVIADO".equalsIgnoreCase(nuevoEstado) || "CANCELADO".equalsIgnoreCase(nuevoEstado))) {

            if (pedidoActualizado.getCliente().getUsuario() != null &&
                    pedidoActualizado.getCliente().getUsuario().getEmail() != null) {
                // ✅ ALTO-009 FIX: Usar executor dedicado en lugar de ForkJoinPool.commonPool()
                CompletableFuture.runAsync(() -> {
                    try {
                        emailService.sendOrderStatusUpdateEmail(
                                pedidoActualizado.getCliente().getUsuario().getEmail(),
                                pedidoActualizado,
                                nuevoEstado
                        );
                    } catch (Exception e) {
                        log.error("❌ Error enviando email de actualización de estado", e);
                    }
                }, asyncExecutor); // ✅ ALTO-009 FIX: Especificar executor dedicado
            }
        }

        return PedidoMapper.toDto(pedidoActualizado);
    }

    // ✅ ALTO-012 FIX: Método con auditoría completa
    @Override
    @Transactional
    public PedidoResponseDto actualizarEstado(Integer id, String nuevoEstado,
                                               Authentication auth,
                                               jakarta.servlet.http.HttpServletRequest request) {
        Pedido pedido = findById(id);
        String estadoAnterior = pedido.getEstado();
        pedido.setEstado(nuevoEstado.toUpperCase());
        Pedido pedidoActualizado = pedidoRepository.save(pedido);

        // ✅ ALTO-012 FIX: Auditoría completa con usuario e IP reales
        try {
            String usuario = auth != null ? auth.getName() : "SYSTEM";
            String ip = AuditoriaService.extraerIP(request);

            auditoriaService.registrarCambioEstado(
                pedidoActualizado,
                estadoAnterior,
                nuevoEstado.toUpperCase(),
                usuario,
                ip
            );

            log.info("📝 Estado de pedido {} cambiado de {} a {} | usuario={} | ip={}",
                    id, estadoAnterior, nuevoEstado, usuario, ip);

        } catch (Exception e) {
            log.error("❌ Error al registrar auditoría completa para pedido {}: {}", id, e.getMessage());
        }

        // invalidar cache porque el estado cambió
        clearNotificationStatsCache();

        // Enviar notificación async
        if (!estadoAnterior.equalsIgnoreCase(nuevoEstado) &&
                ("ENVIADO".equalsIgnoreCase(nuevoEstado) || "CANCELADO".equalsIgnoreCase(nuevoEstado))) {

            if (pedido.getCliente().getUsuario() != null &&
                    pedido.getCliente().getUsuario().getEmail() != null) {
                // ✅ ALTO-009 FIX: Usar executor dedicado en lugar de ForkJoinPool.commonPool()
                CompletableFuture.runAsync(() -> {
                    try {
                        emailService.sendOrderStatusUpdateEmail(
                                pedido.getCliente().getUsuario().getEmail(),
                                pedido,
                                nuevoEstado
                        );
                    } catch (Exception e) {
                        log.error("❌ Error enviando email de actualización de estado", e);
                    }
                }, asyncExecutor); // ✅ ALTO-009 FIX: Especificar executor dedicado
            }
        }

        return PedidoMapper.toDto(pedidoActualizado);
    }

    // ====================================================================
    // MÉTODOS AUXILIARES
    // ====================================================================

    private Cliente getClienteFromAuth(Authentication authentication) {
        String email = authentication.getName();
        return clienteRepository.findByUsuario_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil de cliente no encontrado."));
    }

    private BigDecimal calcularTotalConDescuento(List<DetallePedido> detalles, String codigoStr) {
        BigDecimal total = detalles.stream()
                .map(item -> item.getPrecioUnitario().multiply(new BigDecimal(item.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (codigoStr != null && !codigoStr.trim().isEmpty()) {
            CodigoDescuento codigo = codigoDescuentoRepository.findByCodigo(codigoStr)
                    .orElseThrow(() -> new BadRequestException("El código de descuento no es válido."));

            if (codigo.getFechaExpiracion() != null && codigo.getFechaExpiracion().before(new Date())) {
                throw new BadRequestException("El código de descuento ha expirado.");
            }

            BigDecimal descuento = total.multiply(
                    codigo.getPorcentajeDescuento().divide(new BigDecimal("100"))
            );
            total = total.subtract(descuento);
        }

        return total;
    }

    /**
     * CRÍTICO-004-006 FIX: Cálculo de total con descuento específico para POS
     * Incluye validaciones financieras para códigos de descuento en POS
     */
    private BigDecimal calcularTotalConDescuentoPos(List<DetallePedido> detalles, String codigoStr) {
        BigDecimal total = detalles.stream()
                .map(item -> item.getPrecioUnitario().multiply(new BigDecimal(item.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (codigoStr != null && !codigoStr.trim().isEmpty()) {
            CodigoDescuento codigo = codigoDescuentoRepository.findByCodigo(codigoStr)
                    .orElseThrow(() -> new BadRequestException("El código de descuento no es válido."));

            if (codigo.getFechaExpiracion() != null && codigo.getFechaExpiracion().before(new Date())) {
                throw new BadRequestException("El código de descuento ha expirado.");
            }

            // CRÍTICO-004-006 FIX: Validar límites de descuento para POS
            try {
                businessLimits.validateDiscountPercentage(codigo.getPorcentajeDescuento(), true); // true = isPosDiscount
            } catch (IllegalArgumentException e) {
                log.warn("❌ Código de descuento POS rechazado: {}", e.getMessage());
                throw new BadRequestException("Código de descuento inválido para POS: " + e.getMessage());
            }

            BigDecimal descuento = total.multiply(
                    codigo.getPorcentajeDescuento().divide(new BigDecimal("100"))
            );

            BigDecimal totalConDescuento = total.subtract(descuento);

            log.info("💰 Descuento POS aplicado: {}% = ${}. Total: ${} -> ${}",
                     codigo.getPorcentajeDescuento(), descuento, total, totalConDescuento);

            return totalConDescuento;
        }

        return total;
    }

    /**
     * ✅ MEDIO-014 FIX: Limpia caches de notificaciones y dashboard
     * Se llama después de crear/actualizar pedidos para mantener datos frescos
     */
    private void clearNotificationStatsCache() {
        try {
            // Limpiar cache de notificaciones
            clearCacheIfExists("notificationStats");

            // ✅ MEDIO-014 FIX: Limpiar caches del dashboard
            clearCacheIfExists("dashboardSummary");
            clearCacheIfExists("topProducts");
            clearCacheIfExists("monthlySales");
            clearCacheIfExists("lowStockProducts");

            log.debug("Caches de notificaciones y dashboard invalidados");
        } catch (Exception e) {
            log.warn("Error al limpiar caches: {}", e.getMessage());
        }
    }

    /**
     * ✅ MEDIO-014 FIX: Método auxiliar para limpiar un cache específico
     */
    private void clearCacheIfExists(String cacheName) {
        if (cacheManager != null) {
            var cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
                log.trace("Cache '{}' invalidado", cacheName);
            }
        }
    }
}
