package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.PedidoHistorial;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;

/**
 * ✅ ALTO-012 FIX: Repository para historial de cambios de pedidos
 */
public interface PedidoHistorialRepository extends JpaRepository<PedidoHistorial, Long> {

    /**
     * Obtener historial de un pedido específico ordenado por fecha descendente
     */
    List<PedidoHistorial> findByPedidoIdOrderByFechaCambioDesc(Integer pedidoId);

    /**
     * Obtener historial paginado de un pedido
     */
    Page<PedidoHistorial> findByPedidoIdOrderByFechaCambioDesc(Integer pedidoId, Pageable pageable);

    /**
     * Obtener cambios por usuario en un rango de fechas
     */
    @Query("SELECT ph FROM PedidoHistorial ph WHERE ph.usuarioCambio = :usuario " +
           "AND ph.fechaCambio BETWEEN :fechaInicio AND :fechaFin " +
           "ORDER BY ph.fechaCambio DESC")
    List<PedidoHistorial> findByUsuarioAndFechaBetween(@Param("usuario") String usuario,
                                                       @Param("fechaInicio") Date fechaInicio,
                                                       @Param("fechaFin") Date fechaFin);

    /**
     * Obtener cambios por estado específico
     */
    List<PedidoHistorial> findByEstadoNuevoOrderByFechaCambioDesc(String estadoNuevo);

    /**
     * Contar cambios por pedido
     */
    Long countByPedidoId(Integer pedidoId);

    /**
     * Obtener último cambio de un pedido
     */
    @Query("SELECT ph FROM PedidoHistorial ph WHERE ph.pedido.id = :pedidoId " +
           "ORDER BY ph.fechaCambio DESC")
    List<PedidoHistorial> findTopByPedidoIdOrderByFechaCambioDesc(@Param("pedidoId") Integer pedidoId);

    /**
     * Estadísticas de cambios por usuario
     */
    @Query("SELECT ph.usuarioCambio, COUNT(ph) as total " +
           "FROM PedidoHistorial ph " +
           "WHERE ph.fechaCambio BETWEEN :fechaInicio AND :fechaFin " +
           "GROUP BY ph.usuarioCambio " +
           "ORDER BY total DESC")
    List<Object[]> getEstadisticasCambiosPorUsuario(@Param("fechaInicio") Date fechaInicio,
                                                    @Param("fechaFin") Date fechaFin);
}
