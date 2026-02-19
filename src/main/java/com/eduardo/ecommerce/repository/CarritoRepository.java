package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.Carrito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface CarritoRepository extends JpaRepository<Carrito, Integer> {

    Optional<Carrito> findByClienteId(Integer clienteId);

    /**
     * ✅ OPTIMIZACIÓN: Eliminar todos los items de un carrito con una sola query
     */
    @Modifying
    @Query("DELETE FROM ItemCarrito ic WHERE ic.carrito.id = :carritoId")
    void deleteAllItemsByCarritoId(@Param("carritoId") Integer carritoId);

    /**
     * ✅ MONITOREO: Encontrar carritos abandonados
     */
    @Query("SELECT c FROM Carrito c " +
            "WHERE c.fechaActualizacion < :fecha " +
            "AND SIZE(c.items) > 0")
    List<Carrito> findCarritosAbandonados(@Param("fecha") Date fecha);

    /**
     * ✅ ESTADÍSTICAS: Contar carritos activos
     */
    @Query("SELECT COUNT(c) FROM Carrito c WHERE SIZE(c.items) > 0")
    long countCarritosActivos();

    boolean existsByClienteId(Integer clienteId);

    /**
     * ✅ LIMPIEZA: Eliminar carritos vacíos antiguos
     */
    @Modifying
    @Query("DELETE FROM Carrito c " +
            "WHERE SIZE(c.items) = 0 " +
            "AND c.fechaCreacion < :fecha")
    int deleteCarritosVaciosAntiguos(@Param("fecha") Date fecha);
}