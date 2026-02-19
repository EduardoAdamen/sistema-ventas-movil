package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.config.BusinessLimitsConfig;
import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceConflictException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.entity.*;
import com.eduardo.ecommerce.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Servicio transaccional para operaciones de pedidos
 *
 * CRÍTICO-004-006 FIX: Validaciones financieras integradas
 *
 * Responsabilidades:
 * - Gestión transaccional de pedidos online
 * - Validaciones de límites de negocio
 * - Decremento atómico de stock
 * - Limpieza segura de carrito
 *
 * @author Sistema Transaccional
 * @since CRÍTICO-004-006 fix
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PedidoTxService {

    private final PedidoRepository pedidoRepository;
    private final ClienteRepository clienteRepository;
    private final DireccionRepository direccionRepository;
    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;
    private final CodigoDescuentoRepository codigoDescuentoRepository;
    private final ItemCarritoRepository itemCarritoRepository;

    // CRÍTICO-004-006 FIX: Inyección de configuración de límites
    private final BusinessLimitsConfig businessLimits;

    /**
     * Método transaccional: ejecuta la creación del pedido + decremento de stock + borrado seguro de items del carrito.
     * Todo dentro de una única transacción para evitar inconsistencias.
     *
     * CRÍTICO-004-006 FIX: Validaciones financieras integradas
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, timeout = 60)
    public Pedido crearPedidoOnlineTx(Cliente cliente, Integer direccionId, String codigoDescuento) {
        log.info("🛒 Iniciando creación de pedido online para cliente {}", cliente.getId());

        // cargar carrito
        Carrito carrito = carritoRepository.findByClienteId(cliente.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el carrito del cliente."));

        if (carrito.getItems() == null || carrito.getItems().isEmpty()) {
            throw new BadRequestException("El carrito está vacío.");
        }

        // validar dirección
        Direccion direccion = direccionRepository.findById(direccionId)
                .orElseThrow(() -> new ResourceNotFoundException("dirección", "id", direccionId));

        if (!direccion.getCliente().getId().equals(cliente.getId())) {
            throw new BadRequestException("La dirección no pertenece al cliente actual.");
        }

        // preparar detalles y decrementar stock de manera atómica
        List<DetallePedido> detallesParaCalculo = new ArrayList<>();

        for (ItemCarrito item : new ArrayList<>(carrito.getItems())) {
            Integer productoId = item.getProducto().getId();

            // validación simple de stock con consulta rápida
            Optional<Integer> stockOpt = productoRepository.getStockById(productoId);
            if (stockOpt.isEmpty() || stockOpt.get() < item.getCantidad()) {
                throw new ResourceConflictException("Stock insuficiente para: " + item.getProducto().getNombre());
            }

            int filas = productoRepository.decrementarStockAtomico(productoId, item.getCantidad());
            if (filas == 0) {
                // otro proceso pudo comprar entre la validación y la actualización
                throw new ResourceConflictException("Stock insuficiente para: " + item.getProducto().getNombre());
            }

            // recargar producto actualizado
            Producto producto = productoRepository.findById(productoId)
                    .orElseThrow(() -> new ResourceNotFoundException("producto", "id", productoId));

            BigDecimal precioUnitario = producto.getPrecio();
            BigDecimal subtotal = precioUnitario.multiply(new BigDecimal(item.getCantidad()));

            DetallePedido detalle = DetallePedido.builder()
                    .producto(producto)
                    .cantidad(item.getCantidad())
                    .precioUnitario(precioUnitario)
                    .subtotal(subtotal)
                    .build();

            detallesParaCalculo.add(detalle);
        }

        // calcular total (simple, sin aplicar aquí código de descuento complejo)
        BigDecimal total = detallesParaCalculo.stream()
                .map(d -> d.getPrecioUnitario().multiply(new BigDecimal(d.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // aplicar código de descuento si existe
        BigDecimal totalConDescuento = total;
        if (codigoDescuento != null && !codigoDescuento.trim().isEmpty()) {
            totalConDescuento = aplicarCodigoDescuento(total, codigoDescuento, false);
        }

        // ====================================================================
        // CRÍTICO-004-006 FIX: VALIDACIÓN DE LÍMITES DE NEGOCIO
        // ====================================================================
        try {
            businessLimits.validateOrderAmount(totalConDescuento);
            log.info("✅ Validación de límites de pedido online exitosa: ${}", totalConDescuento);
        } catch (IllegalArgumentException e) {
            log.warn("❌ Pedido rechazado por límites de negocio: {}", e.getMessage());
            throw new BadRequestException(e.getMessage());
        }

        // crear pedido
        Pedido pedido = Pedido.builder()
                .estado("PENDIENTE_PAGO")
                .channel(OrderChannel.ONLINE)
                .total(totalConDescuento)
                .cliente(cliente)
                .direccion(direccion)
                .build();

        if (cliente.getPedidos() == null) cliente.setPedidos(new java.util.HashSet<>());
        cliente.getPedidos().add(pedido);

        Pedido pedidoGuardado = pedidoRepository.save(pedido);

        // asignar detalles y persistir
        for (DetallePedido det : detallesParaCalculo) {
            det.setPedido(pedidoGuardado);
        }
        pedidoGuardado.setDetalle(new java.util.HashSet<>(detallesParaCalculo));
        pedidoRepository.save(pedidoGuardado);

        // BORRADO SEGURO de items del carrito usando JPA (no bulk delete)
        // hacemos copia de la lista para evitar ConcurrentModification
        List<ItemCarrito> itemsToDelete = new ArrayList<>(carrito.getItems());
        for (ItemCarrito ic : itemsToDelete) {
            // delete irá por JPA / EntityManager — mantiene coherencia del persistence context
            itemCarritoRepository.delete(ic);
        }
        // limpiar colección en memoria y persistir carrito
        carrito.getItems().clear();
        carritoRepository.save(carrito);

        log.info("✅ Pedido {} creado exitosamente - Total: ${} - Carrito {} limpiado",
                 pedidoGuardado.getId(), totalConDescuento, carrito.getId());

        return pedidoGuardado;
    }

    /**
     * CRÍTICO-004-006 FIX: Aplicación segura de códigos de descuento con límites
     */
    private BigDecimal aplicarCodigoDescuento(BigDecimal total, String codigoDescuento, boolean isPosDiscount) {
        CodigoDescuento cod = codigoDescuentoRepository.findByCodigo(codigoDescuento)
                .orElseThrow(() -> new BadRequestException("El código de descuento no es válido."));

        if (cod.getFechaExpiracion() != null && cod.getFechaExpiracion().before(new java.util.Date())) {
            throw new BadRequestException("El código de descuento ha expirado.");
        }

        // CRÍTICO-004-006 FIX: Validar límites de descuento
        try {
            businessLimits.validateDiscountPercentage(cod.getPorcentajeDescuento(), isPosDiscount);
        } catch (IllegalArgumentException e) {
            log.warn("❌ Código de descuento rechazado: {}", e.getMessage());
            throw new BadRequestException("Código de descuento inválido: " + e.getMessage());
        }

        BigDecimal descuento = total.multiply(cod.getPorcentajeDescuento().divide(new BigDecimal("100")));
        BigDecimal totalConDescuento = total.subtract(descuento);

        log.info("💰 Descuento aplicado: {}% = ${}. Total: ${} -> ${}",
                 cod.getPorcentajeDescuento(), descuento, total, totalConDescuento);

        return totalConDescuento;
    }
}
