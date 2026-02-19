package com.eduardo.ecommerce.mapper;

import com.eduardo.ecommerce.model.dto.DetallePedidoDto;
import com.eduardo.ecommerce.model.dto.DireccionDto;
import com.eduardo.ecommerce.model.dto.PedidoResponseDto;
import com.eduardo.ecommerce.model.dto.PedidoResumenDto;
import com.eduardo.ecommerce.model.entity.DetallePedido;
import com.eduardo.ecommerce.model.entity.Pedido;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class PedidoMapper {

    /**
     * Convierte Pedido -> PedidoResponseDto (completo para detalles)
     * ✅ Maneja direcciones NULL para ventas POS
     */
    public static PedidoResponseDto toDto(Pedido pedido) {
        if (pedido == null) {
            return null;
        }

        List<DetallePedidoDto> detalles = pedido.getDetalle() != null
                ? pedido.getDetalle().stream()
                .map(PedidoMapper::toDetalleDto)
                .collect(Collectors.toList())
                : Collections.emptyList();

        return PedidoResponseDto.builder()
                .id(pedido.getId())
                .fechaCreacion(pedido.getFechaCreacion())
                .estado(pedido.getEstado())
                .channel(pedido.getChannel())
                .total(pedido.getTotal())
                .clienteId(pedido.getCliente() != null ? pedido.getCliente().getId() : null)
                .clienteNombre(pedido.getCliente() != null
                        ? pedido.getCliente().getNombre() + " " + pedido.getCliente().getApellido()
                        : null)
                // ✅ CRÍTICO: Dirección puede ser NULL para ventas POS
                .direccion(pedido.getDireccion() != null
                        ? DireccionDto.builder()
                        .id(pedido.getDireccion().getId())
                        .calle(pedido.getDireccion().getCalle())
                        .ciudad(pedido.getDireccion().getCiudad())
                        .codigoPostal(pedido.getDireccion().getCodigoPostal())
                        .pais(pedido.getDireccion().getPais())
                        .clienteId(pedido.getDireccion().getCliente() != null
                                ? pedido.getDireccion().getCliente().getId()
                                : null)
                        .build()
                        : null)
                .detalles(detalles)
                .build();
    }

    /**
     * Convierte Pedido -> PedidoResumenDto (para historial de cliente)
     * Usado en el panel de detalles de cliente POS
     */
    public static PedidoResumenDto toResumenDto(Pedido pedido) {
        if (pedido == null) {
            return null;
        }

        int cantidadProductos = 0;
        List<PedidoResumenDto.ProductoResumenDto> productos = Collections.emptyList();

        if (pedido.getDetalle() != null && !pedido.getDetalle().isEmpty()) {
            cantidadProductos = pedido.getDetalle().stream()
                    .mapToInt(d -> d.getCantidad() != null ? d.getCantidad() : 0)
                    .sum();

            productos = pedido.getDetalle().stream()
                    .map(detalle -> PedidoResumenDto.ProductoResumenDto.builder()
                            .productoId(detalle.getProducto() != null ? detalle.getProducto().getId() : null)
                            .nombre(detalle.getProducto() != null ? detalle.getProducto().getNombre() : "Producto desconocido")
                            .cantidad(detalle.getCantidad())
                            .precioUnitario(detalle.getPrecioUnitario())
                            .build())
                    .collect(Collectors.toList());
        }

        return PedidoResumenDto.builder()
                .id(pedido.getId())
                .fechaPedido(pedido.getFechaCreacion())
                .estado(pedido.getEstado() != null ? pedido.getEstado() : "DESCONOCIDO")
                .total(pedido.getTotal())
                .cantidadProductos(cantidadProductos)
                .productos(productos)
                .build();
    }

    /**
     * Convierte DetallePedido -> DetallePedidoDto
     */
    private static DetallePedidoDto toDetalleDto(DetallePedido detalle) {
        if (detalle == null) {
            return null;
        }

        // Calcular subtotal si no está presente
        BigDecimal subtotal = detalle.getSubtotal();
        if (subtotal == null && detalle.getPrecioUnitario() != null) {
            subtotal = detalle.getPrecioUnitario()
                    .multiply(new BigDecimal(detalle.getCantidad() != null ? detalle.getCantidad() : 0));
        }
        if (subtotal == null) {
            subtotal = BigDecimal.ZERO;
        }

        return DetallePedidoDto.builder()
                .id(detalle.getId())
                .cantidad(detalle.getCantidad())
                .precioUnitario(detalle.getPrecioUnitario())
                .productoId(detalle.getProducto() != null ? detalle.getProducto().getId() : null)
                .productoNombre(detalle.getProducto() != null ? detalle.getProducto().getNombre() : null)
                .subtotal(subtotal)
                .build();
    }
}