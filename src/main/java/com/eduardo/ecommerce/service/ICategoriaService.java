package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.CategoriaDto;
import com.eduardo.ecommerce.model.dto.CategoriaOptionDto;
import com.eduardo.ecommerce.model.entity.Categoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List; // Necesario para el listAll sin paginación

/**
 * ✅ ALTO-008 FIX: Servicio de categorías con paginación optimizada
 */
public interface ICategoriaService {

    // Lista completa de DTOs (sin límite - para uso interno cuidadoso)
    List<CategoriaDto> listAll();

    // ✅ ALTO-008 FIX: Lista con límite para evitar OutOfMemory
    List<CategoriaDto> listAll(int limit);

    // ✅ ALTO-008 FIX: Opciones ligeras para selectores/dropdowns
    List<CategoriaOptionDto> listOptions();

    // Lista paginada de DTOs
    Page<CategoriaDto> listAll(Pageable pageable);


    // CRUCIO: El save debe devolver DTO
    CategoriaDto save(CategoriaDto categoriaDto);

    // CRÍTICO: findById debe devolver DTO para la API
    CategoriaDto findById(Integer id);

    // Mantenemos los métodos de entidad para borrado y existencia
    Categoria findEntityById(Integer id); // Nuevo método para obtener la ENTIDAD internamente
    void delete(Categoria categoria);
    boolean existsById(Integer id);
}