package com.eduardo.ecommerce.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.eduardo.ecommerce.model.entity.Cliente;
import java.util.Optional;

public interface ClienteDao extends JpaRepository<Cliente, Integer> {
    Optional<Cliente> findByUsuarioId(Integer usuarioId);
}