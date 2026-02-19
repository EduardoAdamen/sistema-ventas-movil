package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.CategoriaCliente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CategoriaClienteRepository extends JpaRepository<CategoriaCliente, Integer> {

    List<CategoriaCliente> findByIdIn(List<Integer> ids);

    boolean existsByNombreIgnoreCase(String nombre);
}