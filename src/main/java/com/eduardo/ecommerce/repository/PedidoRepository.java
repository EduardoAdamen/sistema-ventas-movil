package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.OrderChannel;
import com.eduardo.ecommerce.model.entity.Pedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * Repositorio Pedido.
 *
 * ✅ ALTO-006 FIX: Agregados métodos optimizados que aprovechan índices de fecha
 * - Evitar expresiones DATE(p.fechaCreacion) = CURRENT_DATE en JPQL (mal para índices).
 * - Usar métodos con BETWEEN :fechaInicio AND :fechaFin (start/end calculados en service).
 */
public interface PedidoRepository extends JpaRepository<Pedido, Integer>, JpaSpecificationExecutor<Pedido> {

    boolean existsByClienteId(Integer clienteId);

    // ✅ ALTO-006 FIX: Método optimizado con índice compuesto cliente_id + fecha
    @Query("SELECT p FROM Pedido p WHERE p.cliente.id = :clienteId ORDER BY p.fechaCreacion DESC")
    Page<Pedido> findByClienteIdOrderByFechaCreacionDesc(
            @Param("clienteId") Integer clienteId,
            Pageable pageable
    );

    // Método legacy mantenido por compatibilidad
    Page<Pedido> findByClienteId(Integer clienteId, Pageable pageable);

    @EntityGraph(attributePaths = {"detalle", "detalle.producto"})
    @Query("SELECT p FROM Pedido p WHERE p.cliente.id = :clienteId ORDER BY p.fechaCreacion DESC")
    List<Pedido> findTop10ByClienteIdOrderByFechaCreacionDesc(
            @Param("clienteId") Integer clienteId,
            Pageable pageable
    );

    @Query("SELECT COALESCE(SUM(p.total), 0) FROM Pedido p WHERE p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO')")
    BigDecimal findTotalRevenue();

    @Query("SELECT FUNCTION('YEAR', p.fechaCreacion), FUNCTION('MONTH', p.fechaCreacion), SUM(p.total) " +
            "FROM Pedido p WHERE p.estado = 'PAGADO' AND p.fechaCreacion >= :startDate " +
            "GROUP BY FUNCTION('YEAR', p.fechaCreacion), FUNCTION('MONTH', p.fechaCreacion) " +
            "ORDER BY 1 ASC, 2 ASC")
    List<Object[]> findMonthlySalesDataSince(@Param("startDate") Date startDate);

    @Query("SELECT p FROM Pedido p JOIN p.cliente c " +
            "WHERE str(p.id) LIKE concat('%', :query, '%') " +
            "OR LOWER(c.nombre) LIKE LOWER(concat('%', :query, '%'))")
    List<Pedido> searchByTerm(@Param("query") String query);

    // ========== MÉTODOS DE ESTADÍSTICAS POR CANAL (uso recomendado) ==========

    @Query("SELECT COALESCE(SUM(p.total), 0.0) FROM Pedido p " +
            "WHERE p.channel = :channel " +
            "AND p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO')")
    Double sumTotalByChannel(@Param("channel") OrderChannel channel);

    @Query("SELECT COUNT(p) FROM Pedido p " +
            "WHERE p.channel = :channel " +
            "AND p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO')")
    Long countByChannel(@Param("channel") OrderChannel channel);

    Page<Pedido> findByChannel(OrderChannel channel, Pageable pageable);

    @Query("SELECT p FROM Pedido p " +
            "WHERE p.cliente.id = :clienteId " +
            "AND p.channel = :channel " +
            "ORDER BY p.fechaCreacion DESC")
    Page<Pedido> findByClienteIdAndChannel(
            @Param("clienteId") Integer clienteId,
            @Param("channel") OrderChannel channel,
            Pageable pageable
    );

    @Query("SELECT AVG(p.total) FROM Pedido p " +
            "WHERE p.channel = :channel " +
            "AND p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO')")
    Double avgTotalByChannel(@Param("channel") OrderChannel channel);

    /**
     * Contar pedidos en un rango de fechas para un canal.
     * RECOMENDADO: calcular start/end en el servicio (zonas horarias controladas) y pasar aquí.
     */
    @Query("SELECT COUNT(p) FROM Pedido p " +
            "WHERE p.channel = :channel " +
            "AND p.fechaCreacion BETWEEN :fechaInicio AND :fechaFin")
    Long countByChannelAndFechaCreacionBetween(
            @Param("channel") OrderChannel channel,
            @Param("fechaInicio") Date fechaInicio,
            @Param("fechaFin") Date fechaFin
    );

    /**
     * Contar pedidos en un rango y por estados (ej: PENDIENTE_PAGO, PAGADO).
     */
    @Query("SELECT COUNT(p) FROM Pedido p " +
            "WHERE p.channel = :channel " +
            "AND p.estado IN :estados " +
            "AND p.fechaCreacion BETWEEN :fechaInicio AND :fechaFin")
    Long countByChannelAndEstadoInAndFechaCreacionBetween(
            @Param("channel") OrderChannel channel,
            @Param("estados") List<String> estados,
            @Param("fechaInicio") Date fechaInicio,
            @Param("fechaFin") Date fechaFin
    );

    // ========== OBSOLETO / DEPRECATED (evitar usar) ==========
    /**
     * @deprecated Evita usar esta consulta en producción (no usa índices correctamente).
     * Usa countByChannelAndFechaCreacionBetween(...) con start/end calculados.
     */
    @Deprecated
    @Query("SELECT COUNT(p) FROM Pedido p " +
            "WHERE p.channel = :channel " +
            "AND DATE(p.fechaCreacion) = CURRENT_DATE")
    Long countTodayByChannel(@Param("channel") OrderChannel channel);

    /**
     * @deprecated Evita usar en producción. Usa sumTotalByChannel + rango.
     */
    @Deprecated
    @Query("SELECT COALESCE(SUM(p.total), 0.0) FROM Pedido p " +
            "WHERE p.channel = :channel " +
            "AND DATE(p.fechaCreacion) = CURRENT_DATE " +
            "AND p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO')")
    Double sumTotalTodayByChannel(@Param("channel") OrderChannel channel);

    // =============================================
    // ALTO-006 FIX: Métodos optimizados con índices
    // =============================================

    /**
     * ✅ OPTIMIZADO: Usa índice estado + fecha para reportes de administración
     */
    @Query("SELECT p FROM Pedido p WHERE p.estado = :estado ORDER BY p.fechaCreacion DESC")
    Page<Pedido> findByEstadoOrderByFechaCreacionDesc(
            @Param("estado") String estado,
            Pageable pageable
    );

    /**
     * ✅ OPTIMIZADO: Usa índice canal + fecha para analytics omnicanal
     */
    @Query("SELECT p FROM Pedido p WHERE p.channel = :channel ORDER BY p.fechaCreacion DESC")
    Page<Pedido> findByChannelOrderByFechaCreacionDesc(
            @Param("channel") OrderChannel channel,
            Pageable pageable
    );

    /**
     * ✅ OPTIMIZADO: Dashboard - pedidos recientes con índice de fecha
     */
    @Query("SELECT p FROM Pedido p ORDER BY p.fechaCreacion DESC")
    List<Pedido> findRecentPedidos(Pageable pageable);

    /**
     * ✅ OPTIMIZADO: Reportes por rango de fechas usando índice
     */
    @Query("""
        SELECT DATE(p.fechaCreacion) as fecha, 
               COUNT(p) as totalPedidos, 
               COALESCE(SUM(CASE WHEN p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO') THEN p.total ELSE 0 END), 0) as totalVentas
        FROM Pedido p 
        WHERE p.fechaCreacion BETWEEN :fechaInicio AND :fechaFin
        GROUP BY DATE(p.fechaCreacion)
        ORDER BY DATE(p.fechaCreacion) DESC
    """)
    List<Object[]> getEstadisticasPorDia(
            @Param("fechaInicio") Date fechaInicio,
            @Param("fechaFin") Date fechaFin
    );

    /**
     * ✅ OPTIMIZADO: Conteo de pedidos por estado en período usando índice
     */
    @Query("""
        SELECT p.estado, COUNT(p) 
        FROM Pedido p 
        WHERE p.fechaCreacion >= :desde 
        GROUP BY p.estado
        ORDER BY COUNT(p) DESC
    """)
    List<Object[]> countByEstadoDesde(@Param("desde") Date desde);
}
