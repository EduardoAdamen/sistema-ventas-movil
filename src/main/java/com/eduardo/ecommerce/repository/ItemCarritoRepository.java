package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.ItemCarrito;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ItemCarritoRepository extends JpaRepository<ItemCarrito, Integer> {

    Optional<ItemCarrito> findByCarritoIdAndProductoId(Integer carritoId, Integer productoId);

    /**
     * ✅ THREAD-SAFE: Buscar item con lock pesimista
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ic FROM ItemCarrito ic WHERE ic.id = :id")
    Optional<ItemCarrito> findByIdForUpdate(@Param("id") Integer id);

    /**
     * ✅ OPERACIÓN ATÓMICA: Incrementar cantidad
     */
    @Modifying
    @Query("UPDATE ItemCarrito ic SET ic.cantidad = ic.cantidad + :incremento " +
            "WHERE ic.id = :id AND ic.cantidad + :incremento <= 100")
    int incrementarCantidad(@Param("id") Integer id, @Param("incremento") Integer incremento);

    /**
     * ✅ OPERACIÓN ATÓMICA: Actualizar cantidad
     */
    @Modifying
    @Query("UPDATE ItemCarrito ic SET ic.cantidad = :cantidad " +
            "WHERE ic.id = :id AND :cantidad <= 100 AND :cantidad > 0")
    int actualizarCantidad(@Param("id") Integer id, @Param("cantidad") Integer cantidad);

    long countByCarritoId(Integer carritoId);

    boolean existsByCarritoIdAndProductoId(Integer carritoId, Integer productoId);
}
