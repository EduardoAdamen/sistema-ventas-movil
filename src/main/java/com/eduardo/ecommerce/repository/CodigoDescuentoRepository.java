package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.CodigoDescuento;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CodigoDescuentoRepository extends JpaRepository<CodigoDescuento, Integer> {
    Optional<CodigoDescuento> findByCodigo(String codigo);
}