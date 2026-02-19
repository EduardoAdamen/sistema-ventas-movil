package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.dto.TopProductDto;
import com.eduardo.ecommerce.model.entity.DetallePedido;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Integer> {
    boolean existsByPedido_ClienteIdAndProducto_Id(Integer clienteId, Integer productoId);

    @Query("SELECT new com.eduardo.ecommerce.model.dto.TopProductDto(dp.producto.id, dp.producto.nombre, SUM(dp.cantidad), SUM(dp.cantidad * dp.precioUnitario)) " +
            "FROM DetallePedido dp " +
            "GROUP BY dp.producto.id, dp.producto.nombre " +
            "ORDER BY SUM(dp.cantidad) DESC")
    List<TopProductDto> findTopSellingProducts(Pageable pageable);
}
