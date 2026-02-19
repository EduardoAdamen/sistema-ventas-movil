package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.Resenia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReseniaRepository extends JpaRepository<Resenia, Integer> {
    Page<Resenia> findByProductoId(Integer productoId, Pageable pageable);
    boolean existsByClienteIdAndProductoId(Integer clienteId, Integer productoId);
}