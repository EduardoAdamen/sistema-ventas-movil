package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.ProductoResponseDto;
import com.eduardo.ecommerce.repository.CategoriaRepository;
import com.eduardo.ecommerce.repository.ProductoRepository;
import com.eduardo.ecommerce.repository.MarcaRepository;
import com.eduardo.ecommerce.model.dto.ProductoDto;
import com.eduardo.ecommerce.model.entity.Categoria;
import com.eduardo.ecommerce.model.entity.Marca;
import com.eduardo.ecommerce.model.entity.Producto;
import com.eduardo.ecommerce.service.IProductoService;
import com.eduardo.ecommerce.service.IFileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ✅ MEDIO-014 FIX: ProductoServiceImpl con invalidación de cache
 */
@Slf4j
@Service
@Transactional(readOnly = true)
public class ProductoServiceImpl implements IProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final IFileStorageService fileStorageService;
    private final MarcaRepository marcaRepository; // <-- NUEVA INYECCIÓN

    public ProductoServiceImpl(ProductoRepository productoRepository, CategoriaRepository categoriaRepository,
                               IFileStorageService fileStorageService, MarcaRepository marcaRepository) { // <-- CONSTRUCTOR ACTUALIZADO
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.fileStorageService = fileStorageService;
        this.marcaRepository = marcaRepository; // <-- ASIGNACIÓN
    }

    // ====================================================================
    // 1. MÉTODOS DE LECTURA (Devuelven DTOs)
    // ====================================================================

    // ✅ Hereda readOnly = true del nivel de clase
    @Override
    public Page<ProductoResponseDto> listAll(Pageable pageable) {
        try {
            Page<Producto> productosPage = productoRepository.findAll(pageable);
            if (!productosPage.hasContent()) {
                throw new ResourceNotFoundException("productos");
            }
            return productosPage.map(this::mapToDto);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al acceder a los datos paginados: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ✅ Hereda readOnly = true del nivel de clase
    @Override
    public Page<ProductoResponseDto> listByCategoria(Integer categoriaId, Pageable pageable) {
        try {
            Page<Producto> productosPage = productoRepository.findByCategoriaId(categoriaId, pageable);
            if (!productosPage.hasContent()) {
                throw new ResourceNotFoundException("productos");
            }
            return productosPage.map(this::mapToDto);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al acceder a los datos: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ✅ Hereda readOnly = true del nivel de clase
    @Override
    public ProductoResponseDto findById(Integer id) {
        Producto producto = findEntityById(id);
        return mapToDto(producto);
    }

    // ✅ Hereda readOnly = true del nivel de clase
    @Override
    public Producto findEntityById(Integer id) {
        try {
            return productoRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("producto", "id", id));
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al buscar el producto: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ====================================================================
    // 2. MÉTODOS DE PERSISTENCIA
    // ====================================================================

    /**
     * ✅ MEDIO-014 FIX: Invalida caches relacionados al guardar producto
     */
    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "productos", allEntries = true),
        @CacheEvict(value = "featuredProducts", allEntries = true),
        @CacheEvict(value = "categoryStats", allEntries = true),
        @CacheEvict(value = "lowStockProducts", allEntries = true),
        @CacheEvict(value = "topProducts", allEntries = true)
    })
    @Override
    public Producto save(ProductoDto productoDto) {
        log.debug("💾 Guardando producto - Invalidando caches relacionados");
        try {
            // ✅ ALTO-005 FIX: Validación explícita de stock
            validarStock(productoDto.getStock());

            // CRÍTICO: Obtener la categoría
            Categoria categoria = categoriaRepository.findById(productoDto.getCategoriaId())
                    .orElseThrow(() -> new ResourceNotFoundException("categoría", "id", productoDto.getCategoriaId()));

            // CRÍTICO: Obtener la marca (es opcional)
            Marca marca = null;
            if (productoDto.getMarcaId() != null) {
                marca = marcaRepository.findById(productoDto.getMarcaId())
                        .orElseThrow(() -> new ResourceNotFoundException("marca", "id", productoDto.getMarcaId()));
            }

            Producto producto;


            if (productoDto.getId() != null) {
                // Es una ACTUALIZACIÓN
                producto = findEntityById(productoDto.getId());

                String oldImageUrl = producto.getImagenUrl();
                String newImageUrl = productoDto.getImagenUrl();

                // Lógica de BORRADO de archivo huérfano
                if (oldImageUrl != null && newImageUrl != null && !oldImageUrl.equals(newImageUrl)) {
                    fileStorageService.delete(oldImageUrl);
                }

                // Actualizamos todos los campos
                producto.setSku(productoDto.getSku());
                producto.setCodigoBarras(productoDto.getCodigoBarras());
                producto.setNombre(productoDto.getNombre());
                producto.setDescripcion(productoDto.getDescripcion());
                producto.setPrecio(productoDto.getPrecio());
                producto.setPeso(productoDto.getPeso());
                producto.setDimensiones(productoDto.getDimensiones());
                producto.setStock(productoDto.getStock());
                producto.setStockMinimo(productoDto.getStockMinimo());
                producto.setUnidadMedida(productoDto.getUnidadMedida());
                producto.setImagenUrl(newImageUrl);
                producto.setActivo(productoDto.getActivo() != null ? productoDto.getActivo() : true);
                producto.setDestacado(productoDto.getDestacado() != null ? productoDto.getDestacado() : false);
                producto.setOferta(productoDto.getOferta() != null ? productoDto.getOferta() : false);
                producto.setTags(productoDto.getTags());
                producto.setCategoria(categoria);
                producto.setMarca(marca);
                // fechas se actualizan automáticamente por la entidad

            } else {
                // Es una CREACIÓN
                producto = Producto.builder()
                        .sku(productoDto.getSku())
                        .codigoBarras(productoDto.getCodigoBarras())
                        .nombre(productoDto.getNombre())
                        .descripcion(productoDto.getDescripcion())
                        .precio(productoDto.getPrecio())
                        .peso(productoDto.getPeso())
                        .dimensiones(productoDto.getDimensiones())
                        .stock(productoDto.getStock())
                        .stockMinimo(productoDto.getStockMinimo())
                        .unidadMedida(productoDto.getUnidadMedida())
                        .imagenUrl(productoDto.getImagenUrl())
                        .activo(productoDto.getActivo() != null ? productoDto.getActivo() : true)
                        .destacado(productoDto.getDestacado() != null ? productoDto.getDestacado() : false)
                        .oferta(productoDto.getOferta() != null ? productoDto.getOferta() : false)
                        .tags(productoDto.getTags())
                        .categoria(categoria)
                        .marca(marca)
                        .build();
            }

            return productoRepository.save(producto);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al guardar el producto: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ====================================================================
    // 3. MÉTODOS DE CONTROL (Delete, Exists)
    // ====================================================================

    /**
     * ✅ MEDIO-014 FIX: Invalida caches relacionados al eliminar producto
     */
    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "productos", allEntries = true),
        @CacheEvict(value = "featuredProducts", allEntries = true),
        @CacheEvict(value = "categoryStats", allEntries = true),
        @CacheEvict(value = "lowStockProducts", allEntries = true),
        @CacheEvict(value = "topProducts", allEntries = true)
    })
    @Override
    public void delete(Producto producto) {
        log.debug("🗑️ Eliminando producto {} - Invalidando caches relacionados", producto.getId());
        try {
            if (!productoRepository.existsById(producto.getId())) {
                throw new ResourceNotFoundException("producto", "id", producto.getId());
            }

            // BORRAR ARCHIVO FÍSICO ASOCIADO ANTES DE BORRAR LA ENTIDAD
            if (producto.getImagenUrl() != null) {
                fileStorageService.delete(producto.getImagenUrl());
            }

            productoRepository.delete(producto);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar el producto: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ✅ Hereda readOnly = true del nivel de clase
    @Override
    public boolean existsById(Integer id) {
        try {
            return productoRepository.existsById(id);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al verificar existencia: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "productos", allEntries = true),
        @CacheEvict(value = "lowStockProducts", allEntries = true)
    })
    @Override
    public void incrementarStock(Integer productoId, Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad a incrementar debe ser un número positivo.");
        }

        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + productoId));

        producto.incrementarStock(cantidad);
        productoRepository.save(producto);
    }

    // ====================================================================
    // MÉTODO PRIVADO DE MAPEO (Sincronizado con DTOs de Producto)
    // ====================================================================
    private ProductoResponseDto mapToDto(Producto producto) {
        Marca marca = producto.getMarca();
        return ProductoResponseDto.builder()
                .id(producto.getId())
                .sku(producto.getSku())
                .codigoBarras(producto.getCodigoBarras())
                .nombre(producto.getNombre())
                .descripcion(producto.getDescripcion())
                .precio(producto.getPrecio())
                .peso(producto.getPeso())
                .dimensiones(producto.getDimensiones())
                .stock(producto.getStock())
                .stockMinimo(producto.getStockMinimo())
                .unidadMedida(producto.getUnidadMedida())
                .imagenUrl(producto.getImagenUrl())
                .activo(producto.getActivo())
                .destacado(producto.getDestacado())
                .oferta(producto.getOferta())
                .tags(producto.getTags())
                .categoriaId(producto.getCategoria() != null ? producto.getCategoria().getId() : null)
                .categoriaNombre(producto.getCategoria() != null ? producto.getCategoria().getNombre() : "Sin Categoría")
                .marcaId(marca != null ? marca.getId() : null)
                .marcaNombre(marca != null ? marca.getNombre() : "Sin Marca")
                .fechaCreacion(producto.getFechaCreacion())
                .fechaActualizacion(producto.getFechaActualizacion())
                .build();
    }

    // ====================================================================
    // MÉTODOS DE VALIDACIÓN (ALTO-005 FIX)
    // ====================================================================

    /**
     * ✅ ALTO-005 FIX: Validación explícita de stock
     */
    private void validarStock(Integer stock) {
        if (stock == null) {
            throw new BadRequestException("El stock es requerido");
        }
        if (stock < 0) {
            throw new BadRequestException("El stock no puede ser negativo: " + stock);
        }
        if (stock > 999999) {
            throw new BadRequestException("El stock no puede exceder 999,999 unidades: " + stock);
        }
    }
}