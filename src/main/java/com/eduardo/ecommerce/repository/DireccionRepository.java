package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.model.entity.Direccion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DireccionRepository extends JpaRepository<Direccion, Integer> {

    /**
     * Busca todas las direcciones asociadas a una entidad Cliente.
     * Reemplaza al antiguo findByClienteId para usar el objeto.
     */
    List<Direccion> findByCliente(Cliente cliente);

    /**
     * Busca una dirección por su ID y la entidad Cliente asociada.
     * Este es el método clave para la validación de pertenencia.
     */
    Optional<Direccion> findByIdAndCliente(Integer id, Cliente cliente);

    /**
     * ✅ NUEVO: Obtener dirección predeterminada del cliente
     */
    Optional<Direccion> findByClienteIdAndEsPredeterminada(Integer clienteId, Boolean esPredeterminada);

    /**
     * ✅ NUEVO: Desmarcar todas las direcciones predeterminadas de un cliente
     * Útil antes de marcar una nueva como predeterminada
     */
    @Modifying
    @Query("UPDATE Direccion d SET d.esPredeterminada = false WHERE d.cliente.id = :clienteId")
    void desmarcarTodasPredeterminadas(@Param("clienteId") Integer clienteId);

    /**
     * Contar direcciones de un cliente
     */
    long countByClienteId(Integer clienteId);

    /**
     * Verificar si existe dirección predeterminada
     */
    boolean existsByClienteIdAndEsPredeterminada(Integer clienteId, Boolean esPredeterminada);
}