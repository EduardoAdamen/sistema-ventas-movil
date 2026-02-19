package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.model.entity.OrderChannel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio de Cliente con soporte para sistema omnicanal (ONLINE y POS)
 *
 * ✅ ALTO-002 FIX: Agregados @EntityGraph para optimizar queries y prevenir N+1
 */
public interface ClienteRepository extends JpaRepository<Cliente, Integer>, JpaSpecificationExecutor<Cliente> {

    // ========== QUERIES BÁSICAS (EXISTENTES) ==========

    Optional<Cliente> findByUsuarioId(Integer usuarioId);

    Optional<Cliente> findByUsuario_Email(String email);

    List<Cliente> findTop5ByOrderByIdDesc();

    boolean existsByUsuario_Id(Integer usuarioId);

    // ========== ALTO-002 FIX: EntityGraph para prevenir N+1 ==========

    /**
     * ✅ FIX N+1: Sobrescribir findAll con EntityGraph para cargar relaciones de una vez
     * Evita queries adicionales cuando se accede a usuario/posInfo
     */
    @Override
    @EntityGraph(attributePaths = {"usuario", "posInfo"})
    Page<Cliente> findAll(Specification<Cliente> spec, Pageable pageable);

    /**
     * ✅ NUEVA: Query optimizada para buscar cliente por ID con todas las relaciones
     * Evita lazy loading exceptions y N+1 queries
     */
    @EntityGraph(attributePaths = {"usuario", "posInfo"})
    @Query("SELECT c FROM Cliente c WHERE c.id = :id")
    Optional<Cliente> findByIdWithRelations(@Param("id") Integer id);

    /**
     * ✅ NUEVA: Query optimizada para listar clientes por canal con relaciones
     * Para casos específicos donde necesitamos filtrar por canal con joins
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
           "LEFT JOIN FETCH c.usuario " +
           "LEFT JOIN FETCH c.posInfo " +
           "WHERE c.registrationChannel = :channel")
    List<Cliente> findAllByChannelWithRelations(@Param("channel") OrderChannel channel);

    // ========== QUERIES PARA BÚSQUEDA POR CANAL ==========

    /**
     * Buscar clientes POS por término (nombre, apellido, teléfono, RFC)
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
            "LEFT JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND (LOWER(c.nombre) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR c.telefono LIKE CONCAT('%', :query, '%') " +
            "OR LOWER(pi.rfc) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Cliente> searchClientesPOS(@Param("query") String query, Pageable pageable);

    /**
     * Buscar clientes ONLINE por término (nombre, apellido, email)
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
            "LEFT JOIN c.usuario u " +
            "WHERE c.registrationChannel = 'ONLINE' " +
            "AND (LOWER(c.nombre) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Cliente> searchClientesOnline(@Param("query") String query, Pageable pageable);

    /**
     * Listar clientes por canal con paginación
     */
    Page<Cliente> findByRegistrationChannel(OrderChannel channel, Pageable pageable);

    // ========== NUEVOS FILTROS PARA CLIENTES POS ==========

    /**
     * Filtrar clientes POS por categoría
     */
    @Query("SELECT c FROM Cliente c " +
            "JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND pi.categoria.id = :categoriaId")
    Page<Cliente> findPosByCategoria(@Param("categoriaId") Integer categoriaId, Pageable pageable);

    /**
     * Filtrar clientes POS por estado activo/inactivo
     */
    @Query("SELECT c FROM Cliente c " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND c.activo = :activo")
    Page<Cliente> findPosByActivo(@Param("activo") Boolean activo, Pageable pageable);

    /**
     * Filtrar clientes POS frecuentes
     */
    @Query("SELECT c FROM Cliente c " +
            "JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND pi.esFrecuente = :esFrecuente")
    Page<Cliente> findPosByFrecuente(@Param("esFrecuente") Boolean esFrecuente, Pageable pageable);

    /**
     * Filtrar clientes POS con/sin datos fiscales
     * Un cliente tiene datos fiscales si su RFC no es nulo, no está vacío y no es el genérico
     */
    @Query("SELECT c FROM Cliente c " +
            "JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND CASE WHEN :tieneDatos = true " +
            "    THEN (pi.rfc IS NOT NULL AND pi.rfc != '' AND pi.rfc != 'XAXX010101000') " +
            "    ELSE (pi.rfc IS NULL OR pi.rfc = '' OR pi.rfc = 'XAXX010101000') " +
            "END")
    Page<Cliente> findPosByDatosFiscales(@Param("tieneDatos") Boolean tieneDatos, Pageable pageable);

    /**
     * Filtrar clientes POS por rango de fechas
     */
    @Query("SELECT c FROM Cliente c " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND c.fechaRegistro BETWEEN :from AND :to")
    Page<Cliente> findPosByFechaRegistroBetween(
            @Param("from") Date from,
            @Param("to") Date to,
            Pageable pageable
    );

    /**
     * FILTRO COMBINADO: Búsqueda + Categoría
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
            "JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND pi.categoria.id = :categoriaId " +
            "AND (LOWER(c.nombre) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR c.telefono LIKE CONCAT('%', :query, '%') " +
            "OR LOWER(pi.rfc) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Cliente> searchPosByCategoriaAndQuery(
            @Param("categoriaId") Integer categoriaId,
            @Param("query") String query,
            Pageable pageable
    );

    /**
     * FILTRO COMBINADO: Búsqueda + Estado Activo
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
            "LEFT JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND c.activo = :activo " +
            "AND (LOWER(c.nombre) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR c.telefono LIKE CONCAT('%', :query, '%') " +
            "OR LOWER(pi.rfc) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Cliente> searchPosByActivoAndQuery(
            @Param("activo") Boolean activo,
            @Param("query") String query,
            Pageable pageable
    );

    /**
     * FILTRO COMBINADO: Búsqueda + Cliente Frecuente
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
            "JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND pi.esFrecuente = :esFrecuente " +
            "AND (LOWER(c.nombre) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR c.telefono LIKE CONCAT('%', :query, '%') " +
            "OR LOWER(pi.rfc) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Cliente> searchPosByFrecuenteAndQuery(
            @Param("esFrecuente") Boolean esFrecuente,
            @Param("query") String query,
            Pageable pageable
    );

    /**
     * FILTRO COMBINADO: Búsqueda + Datos Fiscales
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
            "JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' " +
            "AND CASE WHEN :tieneDatos = true " +
            "    THEN (pi.rfc IS NOT NULL AND pi.rfc != '' AND pi.rfc != 'XAXX010101000') " +
            "    ELSE (pi.rfc IS NULL OR pi.rfc = '' OR pi.rfc = 'XAXX010101000') " +
            "END " +
            "AND (LOWER(c.nombre) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR c.telefono LIKE CONCAT('%', :query, '%') " +
            "OR LOWER(pi.rfc) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Cliente> searchPosByDatosFiscalesAndQuery(
            @Param("tieneDatos") Boolean tieneDatos,
            @Param("query") String query,
            Pageable pageable
    );

    // ========== ENTITYGRAPH QUERIES PARA CARGA OPTIMIZADA ==========

    /**
     * Cargar cliente POS con toda su información relacionada
     * Incluye: posInfo, pedidos, detalles de pedidos, productos
     */
    @EntityGraph(attributePaths = {"posInfo", "posInfo.categoria", "pedidos", "pedidos.detalle", "pedidos.detalle.producto"})
    @Query("SELECT c FROM Cliente c WHERE c.id = :id AND c.registrationChannel = 'POS'")
    Optional<Cliente> findPosClienteWithDetails(@Param("id") Integer id);

    /**
     * Cargar cliente ONLINE con toda su información relacionada
     * Incluye: usuario, pedidos, detalles de pedidos, productos
     */
    @EntityGraph(attributePaths = {"usuario", "pedidos", "pedidos.detalle", "pedidos.detalle.producto"})
    @Query("SELECT c FROM Cliente c WHERE c.id = :id AND c.registrationChannel = 'ONLINE'")
    Optional<Cliente> findOnlineClienteWithDetails(@Param("id") Integer id);

    /**
     * LEGACY: Cargar cliente con usuario y pedidos (sin filtro de canal)
     * Mantener para compatibilidad con código existente
     */
    @EntityGraph(attributePaths = {"usuario", "pedidos", "pedidos.detalle", "pedidos.detalle.producto"})
    @Query("SELECT c FROM Cliente c WHERE c.id = :id")
    Optional<Cliente> findWithUsuarioAndPedidosById(@Param("id") Integer id);

    // ========== QUERIES DE ESTADÍSTICAS ==========

    /**
     * Obtener estadísticas agregadas de múltiples clientes
     * Incluye: total compras, monto total, última compra, estado último pedido
     */
    @Query("""
        SELECT c.id as clienteId, 
               COUNT(CASE WHEN p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO') THEN 1 END) as totalCompras, 
               COALESCE(SUM(CASE WHEN p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO') THEN p.total ELSE 0 END), 0) as montoTotal, 
               MAX(CASE WHEN p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO') THEN p.fechaCreacion END) as ultimaCompra,
               (SELECT p2.estado 
                FROM Pedido p2 
                WHERE p2.cliente.id = c.id 
                ORDER BY p2.fechaCreacion DESC 
                LIMIT 1) as estadoUltimoPedido
        FROM Cliente c 
        LEFT JOIN c.pedidos p 
        WHERE c.id IN :ids 
        GROUP BY c.id
    """)
    List<ClienteStatsProjection> findStatsByClienteIds(@Param("ids") List<Integer> ids);

    /**
     * Projection interface para estadísticas de cliente
     */
    interface ClienteStatsProjection {
        Integer getClienteId();
        Long getTotalCompras();
        Double getMontoTotal();
        Date getUltimaCompra();
        String getEstadoUltimoPedido();
    }

    /**
     * Obtener estado del último pedido de un cliente
     */
    @Query("""
        SELECT p.estado 
        FROM Pedido p 
        WHERE p.cliente.id = :clienteId 
        ORDER BY p.fechaCreacion DESC 
        LIMIT 1
    """)
    String findEstadoUltimoPedidoByClienteId(@Param("clienteId") Integer clienteId);

    /**
     * Contar pedidos completados de un cliente
     */
    @Query("SELECT COUNT(p) FROM Pedido p " +
            "WHERE p.cliente.id = :clienteId " +
            "AND p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO')")
    Long countPedidosByClienteId(@Param("clienteId") Integer clienteId);

    /**
     * Sumar total gastado por un cliente
     */
    @Query("SELECT COALESCE(SUM(p.total), 0.0) FROM Pedido p " +
            "WHERE p.cliente.id = :clienteId " +
            "AND p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO')")
    Double sumTotalByClienteId(@Param("clienteId") Integer clienteId);

    /**
     * Obtener fecha de última compra de un cliente
     */
    @Query("SELECT MAX(p.fechaCreacion) FROM Pedido p " +
            "WHERE p.cliente.id = :clienteId " +
            "AND p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO')")
    Date findUltimaCompraByClienteId(@Param("clienteId") Integer clienteId);

    // ========== QUERIES DE CONTEO ==========

    /**
     * Contar clientes registrados en un rango de fechas
     */
    long countByFechaRegistroBetween(Date from, Date to);

    /**
     * Contar clientes por canal
     */
    long countByRegistrationChannel(OrderChannel channel);

    /**
     * Contar clientes por canal en un rango de fechas
     */
    long countByRegistrationChannelAndFechaRegistroBetween(
            OrderChannel channel,
            Date from,
            Date to
    );

    // ========== QUERIES ESPECÍFICAS DE POS ==========

    /**
     * Contar clientes POS frecuentes
     */
    @Query("SELECT COUNT(c) FROM Cliente c " +
            "JOIN c.posInfo pi " +
            "WHERE c.registrationChannel = 'POS' AND pi.esFrecuente = true")
    Long countClientesPosFrecuentes();

    // ========== BÚSQUEDA GENERAL (LEGACY - Para compatibilidad) ==========

    /**
     * Búsqueda general sin paginación (todos los canales)
     * @deprecated Usar searchClientesOnline() o searchClientesPOS() según el canal
     */
    @Deprecated
    @Query("SELECT c FROM Cliente c LEFT JOIN c.usuario u " +
            "WHERE LOWER(c.nombre) LIKE LOWER(concat('%', :query, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(concat('%', :query, '%')) " +
            "OR LOWER(u.email) LIKE LOWER(concat('%', :query, '%'))")
    List<Cliente> searchByTerm(@Param("query") String query);

    /**
     * Búsqueda general con paginación (todos los canales)
     * @deprecated Usar searchClientesOnline() o searchClientesPOS() según el canal
     */
    @Deprecated
    @Query(value = "SELECT DISTINCT c FROM Cliente c LEFT JOIN c.usuario u " +
            "WHERE LOWER(c.nombre) LIKE LOWER(concat('%', :query, '%')) " +
            "OR LOWER(c.apellido) LIKE LOWER(concat('%', :query, '%')) " +
            "OR LOWER(u.email) LIKE LOWER(concat('%', :query, '%'))",
            countQuery = "SELECT COUNT(DISTINCT c) FROM Cliente c LEFT JOIN c.usuario u " +
                    "WHERE LOWER(c.nombre) LIKE LOWER(concat('%', :query, '%')) " +
                    "OR LOWER(c.apellido) LIKE LOWER(concat('%', :query, '%')) " +
                    "OR LOWER(u.email) LIKE LOWER(concat('%', :query, '%'))")
    Page<Cliente> searchByTerm(@Param("query") String query, Pageable pageable);

    /**
     * Buscar clientes con compras en un rango de fechas
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
            "JOIN c.pedidos p " +
            "WHERE c.registrationChannel = :channel " +
            "AND c.fechaRegistro BETWEEN :from AND :to")
    Page<Cliente> findByChannelAndFechaRegistroBetween(
            @Param("channel") OrderChannel channel,
            @Param("from") Date from,
            @Param("to") Date to,
            Pageable pageable
    );

    /**
     * Buscar clientes SIN compras por canal
     */
    @Query("SELECT c FROM Cliente c " +
            "WHERE c.registrationChannel = :channel " +
            "AND c.pedidos IS EMPTY")
    Page<Cliente> findByChannelWithoutOrders(
            @Param("channel") OrderChannel channel,
            Pageable pageable
    );

    /**
     * Buscar clientes CON compras por canal
     */
    @Query("SELECT DISTINCT c FROM Cliente c " +
            "JOIN c.pedidos p " +
            "WHERE c.registrationChannel = :channel")
    Page<Cliente> findByChannelWithOrders(
            @Param("channel") OrderChannel channel,
            Pageable pageable
    );
}