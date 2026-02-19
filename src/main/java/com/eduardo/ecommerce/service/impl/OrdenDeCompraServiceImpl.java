package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.DetalleOrdenDeCompraDto;
import com.eduardo.ecommerce.model.dto.OrdenDeCompraDto;
import com.eduardo.ecommerce.model.dto.OrdenDeCompraRequestDto;
import com.eduardo.ecommerce.model.entity.*;
import com.eduardo.ecommerce.repository.OrdenDeCompraRepository;
import com.eduardo.ecommerce.repository.ProductoRepository;
import com.eduardo.ecommerce.repository.ProveedorRepository;
import com.eduardo.ecommerce.service.IOrdenDeCompraService;
import com.eduardo.ecommerce.service.IProductoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrdenDeCompraServiceImpl implements IOrdenDeCompraService {

    private final OrdenDeCompraRepository ordenDeCompraRepository;
    private final ProveedorRepository proveedorRepository;
    private final ProductoRepository productoRepository;
    private final IProductoService productoService;

    @Override
    @Transactional(readOnly = true)
    public List<OrdenDeCompraDto> findAll() {
        return ordenDeCompraRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public OrdenDeCompraDto findById(Integer id) {
        OrdenDeCompra ordenDeCompra = ordenDeCompraRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Orden de compra no encontrada con id: " + id));
        return toDto(ordenDeCompra);
    }

    @Override
    @Transactional
    public OrdenDeCompraDto save(OrdenDeCompraRequestDto ordenDeCompraRequestDto) {
        Proveedor proveedor = proveedorRepository.findById(ordenDeCompraRequestDto.getProveedorId())
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con id: " + ordenDeCompraRequestDto.getProveedorId()));

        OrdenDeCompra ordenDeCompra = new OrdenDeCompra();
        ordenDeCompra.setProveedor(proveedor);
        ordenDeCompra.setEstado("PENDIENTE");

        Set<DetalleOrdenDeCompra> detalles = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;

        for (DetalleOrdenDeCompraDto detalleDto : ordenDeCompraRequestDto.getDetalle()) {
            Producto producto = productoRepository.findById(detalleDto.getProductoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + detalleDto.getProductoId()));

            DetalleOrdenDeCompra detalle = new DetalleOrdenDeCompra();
            detalle.setOrdenDeCompra(ordenDeCompra);
            detalle.setProducto(producto);
            detalle.setCantidad(detalleDto.getCantidad());
            detalle.setCostoUnitario(detalleDto.getCostoUnitario());
            BigDecimal subtotal = detalleDto.getCostoUnitario().multiply(BigDecimal.valueOf(detalleDto.getCantidad()));
            detalle.setSubtotal(subtotal);
            detalles.add(detalle);
            total = total.add(subtotal);
        }

        ordenDeCompra.setDetalle(detalles);
        ordenDeCompra.setTotal(total);

        return toDto(ordenDeCompraRepository.save(ordenDeCompra));
    }

    @Override
    @Transactional
    public OrdenDeCompraDto update(Integer id, OrdenDeCompraRequestDto ordenDeCompraRequestDto) {
        OrdenDeCompra ordenDeCompra = ordenDeCompraRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Orden de compra no encontrada con id: " + id));

        if (!"PENDIENTE".equals(ordenDeCompra.getEstado())) {
            throw new BadRequestException("Solo se pueden modificar órdenes de compra en estado PENDIENTE");
        }

        Proveedor proveedor = proveedorRepository.findById(ordenDeCompraRequestDto.getProveedorId())
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con id: " + ordenDeCompraRequestDto.getProveedorId()));

        ordenDeCompra.setProveedor(proveedor);

        // Simple approach: clear details and add new ones
        ordenDeCompra.getDetalle().clear();
        BigDecimal total = BigDecimal.ZERO;

        for (DetalleOrdenDeCompraDto detalleDto : ordenDeCompraRequestDto.getDetalle()) {
            Producto producto = productoRepository.findById(detalleDto.getProductoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + detalleDto.getProductoId()));

            DetalleOrdenDeCompra detalle = new DetalleOrdenDeCompra();
            detalle.setOrdenDeCompra(ordenDeCompra);
            detalle.setProducto(producto);
            detalle.setCantidad(detalleDto.getCantidad());
            detalle.setCostoUnitario(detalleDto.getCostoUnitario());
            BigDecimal subtotal = detalleDto.getCostoUnitario().multiply(BigDecimal.valueOf(detalleDto.getCantidad()));
            detalle.setSubtotal(subtotal);
            ordenDeCompra.getDetalle().add(detalle);
            total = total.add(subtotal);
        }

        ordenDeCompra.setTotal(total);

        return toDto(ordenDeCompraRepository.save(ordenDeCompra));
    }

    @Override
    @Transactional
    public void delete(Integer id) {
        OrdenDeCompra ordenDeCompra = ordenDeCompraRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Orden de compra no encontrada con id: " + id));

        if (!"PENDIENTE".equals(ordenDeCompra.getEstado())) {
            throw new BadRequestException("Solo se pueden eliminar órdenes de compra en estado PENDIENTE");
        }

        ordenDeCompraRepository.deleteById(id);
    }
    
    @Override
    @Transactional
    public OrdenDeCompraDto receiveOrder(Integer id) {
        OrdenDeCompra ordenDeCompra = ordenDeCompraRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Orden de compra no encontrada con id: " + id));

        if (!"PENDIENTE".equals(ordenDeCompra.getEstado())) {
            throw new BadRequestException("La orden de compra ya ha sido recibida o está en un estado no válido.");
        }

        for (DetalleOrdenDeCompra detalle : ordenDeCompra.getDetalle()) {
            productoService.incrementarStock(detalle.getProducto().getId(), detalle.getCantidad());
        }

        ordenDeCompra.setEstado("RECIBIDA");
        ordenDeCompra.setFechaRecepcion(new Date());
        return toDto(ordenDeCompraRepository.save(ordenDeCompra));
    }


    private OrdenDeCompraDto toDto(OrdenDeCompra ordenDeCompra) {
        OrdenDeCompraDto dto = new OrdenDeCompraDto();
        dto.setId(ordenDeCompra.getId());
        dto.setProveedorId(ordenDeCompra.getProveedor().getId());
        dto.setProveedorNombre(ordenDeCompra.getProveedor().getNombre());
        dto.setFechaCreacion(ordenDeCompra.getFechaCreacion());
        dto.setFechaRecepcion(ordenDeCompra.getFechaRecepcion());
        dto.setEstado(ordenDeCompra.getEstado());
        dto.setTotal(ordenDeCompra.getTotal());
        dto.setDetalle(ordenDeCompra.getDetalle().stream().map(this::toDto).collect(Collectors.toList()));
        return dto;
    }

    private DetalleOrdenDeCompraDto toDto(DetalleOrdenDeCompra detalle) {
        DetalleOrdenDeCompraDto dto = new DetalleOrdenDeCompraDto();
        dto.setId(detalle.getId());
        dto.setProductoId(detalle.getProducto().getId());
        dto.setProductoNombre(detalle.getProducto().getNombre());
        dto.setCantidad(detalle.getCantidad());
        dto.setCostoUnitario(detalle.getCostoUnitario());
        dto.setSubtotal(detalle.getSubtotal());
        return dto;
    }
}
