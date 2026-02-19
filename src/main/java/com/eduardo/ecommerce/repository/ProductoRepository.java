package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.Producto;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio de Productos con operaciones thread-safe para producción
 */
@Repository
public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    // ====================================================================
    // OPERACIONES DE CONSULTA (READ) - Métodos Originales
    // ====================================================================

    /**
     * Buscar productos por categoría con paginación
     */
    Page<Producto> findByCategoriaId(Integer categoriaId, Pageable pageable);

    /**
     * Contar productos con stock bajo o igual al umbral
     */
    Long countByStockLessThanEqual(int stockThreshold);

    /**
     * Obtener top 5 productos con stock más bajo
     * Útil para alertas de inventario
     */
    List<Producto> findTop5ByStockLessThanEqualOrderByStockAsc(int stockThreshold);

    /**
     * Buscar productos por término (nombre o descripción)
     */
    @Query("SELECT p FROM Producto p WHERE " +
            "LOWER(p.nombre) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(p.descripcion) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Producto> searchByTerm(@Param("query") String query);

    /**
     * Buscar productos por término con paginación
     * MEJORADO: Versión paginada para mejor rendimiento
     */
    @Query("SELECT p FROM Producto p WHERE " +
            "LOWER(p.nombre) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(p.descripcion) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Producto> searchByTermPaginated(@Param("query") String query, Pageable pageable);

    // ====================================================================
    // OPERACIONES THREAD-SAFE PARA PRODUCCIÓN
    // ====================================================================

    /**
     * ✅ CRÍTICO: Busca producto con lock pesimista para actualización
     * Usa esto cuando necesites modificar el stock de forma segura
     *
     * Ejemplo de uso:
     * Producto producto = productoRepository.findByIdForUpdate(id)
     *     .orElseThrow(...);
     * producto.setStock(producto.getStock() - cantidad);
     * productoRepository.save(producto);
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "javax.persistence.lock.timeout", value = "5000")})
    @Query("SELECT p FROM Producto p WHERE p.id = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Integer id);

    /**
     * ✅ OPERACIÓN ATÓMICA: Decrementa stock solo si hay suficiente
     * Esta es la forma MÁS SEGURA de decrementar stock en producción
     *
     * Retorna:
     * - 1 si la operación fue exitosa (había stock suficiente)
     * - 0 si no había stock suficiente o el producto no existe
     *
     * Ejemplo de uso:
     * int resultado = productoRepository.decrementarStockAtomico(productoId, cantidad);
     * if (resultado == 0) {
     *     throw new ResourceConflictException("Stock insuficiente");
     * }
     */
    @Modifying
    @Query("UPDATE Producto p SET p.stock = p.stock - :cantidad " +
            "WHERE p.id = :id AND p.stock >= :cantidad")
    int decrementarStockAtomico(@Param("id") Integer id,
                                @Param("cantidad") Integer cantidad);

    /**
     * ✅ OPERACIÓN ATÓMICA: Incrementa stock
     * Útil para devoluciones, cancelaciones o reabastecimiento
     *
     * Retorna número de filas afectadas (1 = éxito, 0 = producto no existe)
     */
    @Modifying
    @Query("UPDATE Producto p SET p.stock = p.stock + :cantidad " +
            "WHERE p.id = :id")
    int incrementarStock(@Param("id") Integer id,
                         @Param("cantidad") Integer cantidad);

    /**
     * ✅ OPERACIÓN ATÓMICA: Establece stock directamente
     * Útil para ajustes de inventario o sincronización
     */
    @Modifying
    @Query("UPDATE Producto p SET p.stock = :nuevoStock " +
            "WHERE p.id = :id")
    int actualizarStock(@Param("id") Integer id,
                        @Param("nuevoStock") Integer nuevoStock);

    /**
     * Verificar stock disponible sin lock (consulta rápida)
     * Útil para validaciones preliminares sin bloquear el producto
     */
    @Query("SELECT p.stock FROM Producto p WHERE p.id = :id")
    Optional<Integer> getStockById(@Param("id") Integer id);

    /**
     * Verificar si hay stock suficiente
     * Útil para validaciones rápidas sin bloquear
     */
    @Query("SELECT CASE WHEN p.stock >= :cantidad THEN true ELSE false END " +
            "FROM Producto p WHERE p.id = :id")
    Optional<Boolean> hayStockSuficiente(@Param("id") Integer id,
                                         @Param("cantidad") Integer cantidad);

    // ====================================================================
    // QUERIES OPTIMIZADAS PARA REPORTES
    // ====================================================================

    /**
     * Contar productos con stock bajo (para health checks)
     */
    @Query("SELECT COUNT(p) FROM Producto p WHERE p.stock < :umbral")
    long countByStockLessThan(@Param("umbral") Integer umbral);

    /**
     * Obtener productos con stock crítico
     * MEJORADO: Incluye información de categoría
     */
    @Query("SELECT p FROM Producto p " +
            "LEFT JOIN FETCH p.categoria " +
            "WHERE p.stock < :umbral " +
            "ORDER BY p.stock ASC")
    List<Producto> findProductosStockCritico(@Param("umbral") Integer umbral);

    /**
     * Obtener productos más vendidos (basado en nombre - requiere análisis adicional)
     * Placeholder para futuras mejoras con tabla de estadísticas
     */
    @Query("SELECT p FROM Producto p " +
            "ORDER BY p.id DESC")
    Page<Producto> findProductosMasVendidos(Pageable pageable);

    /**
     * Buscar productos por rango de precio
     */
    @Query("SELECT p FROM Producto p WHERE p.precio BETWEEN :precioMin AND :precioMax")
    Page<Producto> findByRangoPrecio(@Param("precioMin") Double precioMin,
                                     @Param("precioMax") Double precioMax,
                                     Pageable pageable);

    /**
     * Buscar productos disponibles (con stock > 0)
     */
    @Query("SELECT p FROM Producto p WHERE p.stock > 0")
    Page<Producto> findProductosDisponibles(Pageable pageable);

    /**
     * Buscar productos por categoría con stock disponible
     */
    @Query("SELECT p FROM Producto p " +
            "WHERE p.categoria.id = :categoriaId AND p.stock > 0")
    Page<Producto> findByCategoriaIdConStock(@Param("categoriaId") Integer categoriaId,
                                             Pageable pageable);

    // ====================================================================
    // QUERIES BATCH PARA OPTIMIZACIÓN
    // ====================================================================

    /**
     * Obtener múltiples productos por IDs (optimizado con IN)
     * Útil para cargar productos del carrito
     */
    @Query("SELECT p FROM Producto p WHERE p.id IN :ids")
    List<Producto> findAllByIds(@Param("ids") List<Integer> ids);

    /**
     * Verificar existencia de múltiples productos
     */
    @Query("SELECT p.id FROM Producto p WHERE p.id IN :ids")
    List<Integer> findExistingIds(@Param("ids") List<Integer> ids);

    /**
     * Obtener stock de múltiples productos
     * Retorna Map<productoId, stock>
     */
    @Query("SELECT p.id, p.stock FROM Producto p WHERE p.id IN :ids")
    List<Object[]> getStockByIds(@Param("ids") List<Integer> ids);

    // ====================================================================
    // ESTADÍSTICAS Y MÉTRICAS
    // ====================================================================

    /**
     * Obtener valor total del inventario
     */
    @Query("SELECT SUM(p.precio * p.stock) FROM Producto p")
    Optional<Double> calcularValorInventario();

    /**
     * Contar productos por categoría
     */
    @Query("SELECT p.categoria.id, COUNT(p) FROM Producto p " +
            "GROUP BY p.categoria.id")
    List<Object[]> countProductosPorCategoria();

    /**
     * Obtener estadísticas de stock
     */
    @Query("SELECT " +
            "COUNT(p) as total, " +
            "SUM(CASE WHEN p.stock = 0 THEN 1 ELSE 0 END) as sinStock, " +
            "SUM(CASE WHEN p.stock > 0 AND p.stock <= 5 THEN 1 ELSE 0 END) as stockBajo, " +
            "SUM(CASE WHEN p.stock > 5 THEN 1 ELSE 0 END) as stockNormal " +
            "FROM Producto p")
    Object[] getEstadisticasStock();
}