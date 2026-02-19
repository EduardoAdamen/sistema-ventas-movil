package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.dto.CategoriaDto;
import com.eduardo.ecommerce.model.dto.CategoriaOptionDto;
import com.eduardo.ecommerce.model.entity.Categoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * ✅ ALTO-008 FIX: Repository con queries optimizadas para paginación
 */
public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

    @Query("SELECT new com.eduardo.ecommerce.model.dto.CategoriaDto(c.id, c.nombre, c.descripcion, COUNT(p.id)) " +
            "FROM Categoria c LEFT JOIN Producto p ON c.id = p.categoria.id " +
            "GROUP BY c.id, c.nombre, c.descripcion")
    Page<CategoriaDto> findAllWithProductCount(Pageable pageable);

    // ✅ ALTO-008 FIX: Proyección ligera para selectores/dropdowns
    @Query("SELECT new com.eduardo.ecommerce.model.dto.CategoriaOptionDto(c.id, c.nombre) " +
           "FROM Categoria c ORDER BY c.nombre")
    List<CategoriaOptionDto> findAllOptions();
}
