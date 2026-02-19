package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.ProductoDto;
import com.eduardo.ecommerce.model.dto.ProductoResponseDto; // Importante
import com.eduardo.ecommerce.model.entity.Producto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IProductoService {

    // 1. LISTADO GENERAL: Devuelve DTOs paginados (Resuelve el error de serialización)
    Page<ProductoResponseDto> listAll(Pageable pageable);

    // 2. LISTADO POR CATEGORÍA: Devuelve DTOs paginados
    Page<ProductoResponseDto> listByCategoria(Integer categoriaId, Pageable pageable); // <-- CORREGIDO

    // 3. LECTURA ÚNICA: Devuelve el DTO de respuesta
    ProductoResponseDto findById(Integer id); // <-- CORREGIDO

    // 4. PERSISTENCIA: Devuelve la entidad al guardar (lo dejamos así para el DTO interno del POST/PUT)
    Producto save(ProductoDto productoDto);

    // 5. SOPORTE INTERNO (Para DELETE y validación)
    Producto findEntityById(Integer id); // Mantenemos un método para obtener la ENTIDAD
    void delete(Producto producto);
    boolean existsById(Integer id);

    void incrementarStock(Integer productoId, Integer cantidad);
}