package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.DetalleOrdenDeCompra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DetalleOrdenDeCompraRepository extends JpaRepository<DetalleOrdenDeCompra, Integer> {
}
