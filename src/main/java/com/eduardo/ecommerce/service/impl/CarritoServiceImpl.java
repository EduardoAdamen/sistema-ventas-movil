package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.config.BusinessLimitsConfig;
import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.CarritoDto;
import com.eduardo.ecommerce.model.dto.ItemCarritoDto;
import com.eduardo.ecommerce.model.entity.Carrito;
import com.eduardo.ecommerce.model.entity.ItemCarrito;
import com.eduardo.ecommerce.model.entity.Producto;
import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.repository.CarritoRepository;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.repository.ItemCarritoRepository;
import com.eduardo.ecommerce.repository.ProductoRepository;
import com.eduardo.ecommerce.service.ICarritoService;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true) // ✅ Por defecto, todos los métodos son de solo lectura
public class CarritoServiceImpl implements ICarritoService {

    private final CarritoRepository carritoRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final ItemCarritoRepository itemCarritoRepository;

    // ✅ MEDIO-003 FIX: Usar configuración centralizada en lugar de magic numbers
    private final BusinessLimitsConfig businessLimits;

    public CarritoServiceImpl(CarritoRepository carritoRepository,
                              ClienteRepository clienteRepository,
                              ProductoRepository productoRepository,
                              ItemCarritoRepository itemCarritoRepository,
                              BusinessLimitsConfig businessLimits) { // ✅ MEDIO-003 FIX
        this.carritoRepository = carritoRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.itemCarritoRepository = itemCarritoRepository;
        this.businessLimits = businessLimits; // ✅ MEDIO-003 FIX
    }

    // ✅ Sobrescribe con transacción de escritura
    @Transactional // Sin readOnly = permite escritura
    @Override
    public CarritoDto getOrCreateCarritoByClienteId(Integer clienteId) {
        try {
            Carrito carrito = carritoRepository.findByClienteId(clienteId)
                    .orElseGet(() -> crearCarritoParaCliente(clienteId));

            List<ItemCarritoDto> itemsDto = carrito.getItems().stream()
                    .map(item -> {
                        Producto prod = item.getProducto();
                        BigDecimal precio = (prod != null && prod.getPrecio() != null) ? prod.getPrecio() : BigDecimal.ZERO;
                        BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(item.getCantidad()));
                        return ItemCarritoDto.builder()
                                .id(item.getId())
                                .cantidad(item.getCantidad())
                                .productoId(prod != null ? prod.getId() : null)
                                .productoNombre(prod != null ? prod.getNombre() : null)
                                .productoPrecio(precio)
                                .productoStock(prod != null ? prod.getStock() : null)
                                .subtotal(subtotal)
                                .build();
                    })
                    .collect(Collectors.toList());

            BigDecimal total = itemsDto.stream()
                    .map(i -> i.getSubtotal() != null ? i.getSubtotal() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            int totalItems = itemsDto.stream()
                    .mapToInt(i -> i.getCantidad() != null ? i.getCantidad() : 0)
                    .sum();

            return CarritoDto.builder()
                    .id(carrito.getId())
                    .clienteId(carrito.getCliente() != null ? carrito.getCliente().getId() : null)
                    .items(itemsDto)
                    .total(total)
                    .totalItems(totalItems)
                    .build();

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al obtener o crear el carrito: " +
                    (ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage()));
        }
    }

    private Carrito crearCarritoParaCliente(Integer clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", clienteId));

        Carrito nuevoCarrito = Carrito.builder()
                .cliente(cliente)
                .items(new ArrayList<>())
                .build();

        return carritoRepository.save(nuevoCarrito);
    }

    // ✅ Sobrescribe con transacción de escritura
    @Transactional // Sin readOnly = permite escritura
    @Override
    public CarritoDto addItemToCarrito(Integer clienteId, ItemCarritoDto itemDto) {
        try {
            if (itemDto == null || itemDto.getProductoId() == null) {
                throw new BadRequestException("Item inválido");
            }
            if (itemDto.getCantidad() == null || itemDto.getCantidad() < 1) {
                throw new BadRequestException("La cantidad debe ser mayor a 0");
            }
            // ✅ MEDIO-003 FIX: Usar configuración en lugar de magic number
            if (itemDto.getCantidad() > businessLimits.getCarritoMaxCantidadPorItem()) {
                throw new BadRequestException("La cantidad máxima por item es " + businessLimits.getCarritoMaxCantidadPorItem());
            }

            Carrito carrito = carritoRepository.findByClienteId(clienteId)
                    .orElseGet(() -> crearCarritoParaCliente(clienteId));

            Producto producto = productoRepository.findById(itemDto.getProductoId())
                    .orElseThrow(() -> new ResourceNotFoundException("producto", "id", itemDto.getProductoId()));

            // verificar stock disponible
            if (producto.getStock() < itemDto.getCantidad()) {
                throw new BadRequestException("Stock insuficiente para el producto: " + producto.getNombre());
            }

            Optional<ItemCarrito> itemExistente = itemCarritoRepository
                    .findByCarritoIdAndProductoId(carrito.getId(), producto.getId());

            // ✅ MEDIO-003 FIX: Usar configuración en lugar de magic number
            int currentDistinctItems = (carrito.getItems() == null) ? 0 : carrito.getItems().size();
            if (!itemExistente.isPresent() && currentDistinctItems >= businessLimits.getCarritoMaxItems()) {
                throw new BadRequestException("Se alcanzó el límite de items permitidos en el carrito (" + businessLimits.getCarritoMaxItems() + ")");
            }

            if (itemExistente.isPresent()) {
                ItemCarrito item = itemExistente.get();
                int nuevaCantidad = item.getCantidad() + itemDto.getCantidad();
                // ✅ MEDIO-003 FIX: Usar configuración en lugar de magic number
                if (nuevaCantidad > businessLimits.getCarritoMaxCantidadPorItem()) {
                    throw new BadRequestException("La cantidad máxima por item es " + businessLimits.getCarritoMaxCantidadPorItem());
                }
                if (producto.getStock() < nuevaCantidad) {
                    throw new BadRequestException("Stock insuficiente para el producto: " + producto.getNombre());
                }
                item.setCantidad(nuevaCantidad);
                itemCarritoRepository.save(item);
            } else {
                ItemCarrito nuevoItem = ItemCarrito.builder()
                        .cantidad(itemDto.getCantidad())
                        .carrito(carrito)
                        .producto(producto)
                        .build();
                carrito.getItems().add(nuevoItem);
                itemCarritoRepository.save(nuevoItem);
            }

            carritoRepository.save(carrito);

            // Devolver estado actualizado del carrito
            return getOrCreateCarritoByClienteId(clienteId);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al agregar item al carrito: " +
                    (ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage()));
        }
    }

    // ✅ Sobrescribe con transacción de escritura
    @Transactional // Sin readOnly = permite escritura
    @Override
    public CarritoDto updateItemCarrito(Integer clienteId, Integer itemId, Integer cantidad) {
        try {
            if (cantidad == null || cantidad < 1) {
                throw new BadRequestException("Cantidad inválida");
            }
            // ✅ MEDIO-003 FIX: Usar configuración en lugar de magic number
            if (cantidad > businessLimits.getCarritoMaxCantidadPorItem()) {
                throw new BadRequestException("La cantidad máxima por item es " + businessLimits.getCarritoMaxCantidadPorItem());
            }

            Carrito carrito = carritoRepository.findByClienteId(clienteId)
                    .orElseThrow(() -> new ResourceNotFoundException("carrito"));

            ItemCarrito item = itemCarritoRepository.findById(itemId)
                    .orElseThrow(() -> new ResourceNotFoundException("item del carrito", "id", itemId));

            if (!item.getCarrito().getId().equals(carrito.getId())) {
                throw new BadRequestException("El item no pertenece a este carrito");
            }

            if (item.getProducto().getStock() < cantidad) {
                throw new BadRequestException("Stock insuficiente para el producto: " + item.getProducto().getNombre());
            }

            item.setCantidad(cantidad);
            itemCarritoRepository.save(item);
            carritoRepository.save(carrito);

            return getOrCreateCarritoByClienteId(clienteId);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al actualizar item del carrito: " +
                    (ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage()));
        }
    }
    // ✅ Sobrescribe con transacción de escritura
    @Transactional // Sin readOnly = permite escritura
    @Override
    public void removeItemFromCarrito(Integer clienteId, Integer itemId) {
        try {
            Carrito carrito = carritoRepository.findByClienteId(clienteId)
                    .orElseThrow(() -> new ResourceNotFoundException("carrito"));

            ItemCarrito item = itemCarritoRepository.findById(itemId)
                    .orElseThrow(() -> new ResourceNotFoundException("item del carrito", "id", itemId));

            if (!item.getCarrito().getId().equals(carrito.getId())) {
                throw new BadRequestException("El item no pertenece a este carrito");
            }

            // Eliminar el item por repo (operación JPA normal)
            itemCarritoRepository.deleteById(item.getId());

            // Asegurar consistencia en el contexto: quitar de la colección en memoria
            if (carrito.getItems() != null) {
                carrito.getItems().removeIf(i -> i.getId().equals(item.getId()));
            }

            // Persistir el carrito para que el estado en BD y contexto coincidan
            carritoRepository.save(carrito);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar item del carrito: " +
                    (ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage()));
        }
    }

    // ✅ Sobrescribe con transacción de escritura
    @Transactional // Sin readOnly = permite escritura
    @Override
    public void clearCarrito(Integer clienteId) {
        try {
            Carrito carrito = carritoRepository.findByClienteId(clienteId)
                    .orElseThrow(() -> new ResourceNotFoundException("carrito"));

            // 1) Bulk delete eficiente (usa el método @Modifying del repo)
            carritoRepository.deleteAllItemsByCarritoId(carrito.getId());

            // 2) Dejar la colección en memoria consistente (evita StaleState)
            if (carrito.getItems() != null) {
                carrito.getItems().clear();
            }

            // 3) Persistir el carrito (asegura que el contexto JPA refleje el estado)
            carritoRepository.save(carrito);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al vaciar el carrito: " +
                    (ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage()));
        }
    }

}
