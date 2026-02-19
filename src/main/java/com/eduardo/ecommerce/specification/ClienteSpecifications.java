package com.eduardo.ecommerce.specification;

import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.model.entity.ClientePosInfo;
import com.eduardo.ecommerce.model.entity.OrderChannel;
import com.eduardo.ecommerce.model.entity.Pedido;
import com.eduardo.ecommerce.model.entity.Usuario;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Clase de utilidad para construir Specifications dinámicas para la entidad Cliente.
 * Soporta filtros para clientes ONLINE y POS de manera unificada.
 *
 * Mejores prácticas aplicadas:
 * - Subconsultas correlacionadas para conCompras/sinCompras (eficiente en grandes volúmenes)
 * - LEFT JOINs para evitar pérdida de datos
 * - DISTINCT para evitar duplicados
 * - Predicados opcionales (null-safe)
 */
public final class ClienteSpecifications {

    // =======================================================================
    // SPECIFICATIONS PARA CLIENTES ONLINE
    // =======================================================================

    /**
     * Construye una Specification para filtrar clientes ONLINE
     * basada en múltiples criterios opcionales.
     *
     * @param searchTerm         Término de búsqueda (nombre, apellido, email de usuario)
     * @param channel            Canal de registro (enum OrderChannel)
     * @param fechaRegistroDesde Fecha de registro 'desde' (inclusive)
     * @param fechaRegistroHasta Fecha de registro 'hasta' (inclusive)
     * @param conCompras         Si es true, filtra clientes con al menos 1 pedido
     * @param sinCompras         Si es true, filtra clientes sin pedidos
     * @return Specification<Cliente> lista para usar en findAll()
     */
    public static Specification<Cliente> buildClienteSpecification(
            String searchTerm,
            OrderChannel channel,
            Date fechaRegistroDesde,
            Date fechaRegistroHasta,
            Boolean conCompras,
            Boolean sinCompras
    ) {
        return (Root<Cliente> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Filtro: searchTerm (nombre, apellido, usuario.email)
            if (searchTerm != null && !searchTerm.trim().isEmpty()) {
                String pattern = "%" + searchTerm.toLowerCase().trim() + "%";

                // LEFT JOIN con Usuario
                Join<Cliente, Usuario> usuarioJoin = root.join("usuario", JoinType.LEFT);

                Predicate pNombre = cb.like(cb.lower(root.get("nombre")), pattern);
                Predicate pApellido = cb.like(cb.lower(root.get("apellido")), pattern);
                Predicate pEmail = cb.like(cb.lower(usuarioJoin.get("email")), pattern);

                predicates.add(cb.or(pNombre, pApellido, pEmail));
                query.distinct(true);
            }

            // 2. Filtro: channel (OrderChannel)
            if (channel != null) {
                predicates.add(cb.equal(root.get("registrationChannel"), channel));
            }

            // 3. Filtro: fechaRegistro (Rango)
            if (fechaRegistroDesde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaRegistro"), fechaRegistroDesde));
            }
            if (fechaRegistroHasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaRegistro"), fechaRegistroHasta));
            }

            // 4. y 5. Filtros: conCompras / sinCompras (usando subconsultas)
            if (Boolean.TRUE.equals(conCompras)) {
                Subquery<Long> subquery = query.subquery(Long.class);
                Root<Pedido> subRoot = subquery.from(Pedido.class);
                subquery.select(cb.count(subRoot.get("id")));
                subquery.where(cb.equal(subRoot.get("cliente"), root));
                predicates.add(cb.greaterThan(subquery, 0L));

            } else if (Boolean.TRUE.equals(sinCompras)) {
                Subquery<Long> subquery = query.subquery(Long.class);
                Root<Pedido> subRoot = subquery.from(Pedido.class);
                subquery.select(cb.count(subRoot.get("id")));
                subquery.where(cb.equal(subRoot.get("cliente"), root));
                predicates.add(cb.equal(subquery, 0L));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    // =======================================================================
    // SPECIFICATIONS PARA CLIENTES POS
    // =======================================================================

    /**
     * Construye una Specification para filtrar clientes POS
     * con todos los criterios específicos del punto de venta.
     *
     * @param searchTerm         Término de búsqueda (nombre, apellido, teléfono, RFC, razón social)
     * @param categoriaId        ID de categoría de cliente
     * @param activo             Estado activo/inactivo
     * @param esFrecuente        Cliente frecuente
     * @param tieneDatosFiscales Tiene datos fiscales válidos
     * @param fechaRegistroDesde Fecha de registro desde
     * @param fechaRegistroHasta Fecha de registro hasta
     * @return Specification<Cliente> optimizada para clientes POS
     */
    public static Specification<Cliente> buildClientePosSpecification(
            String searchTerm,
            Integer categoriaId,
            Boolean activo,
            Boolean esFrecuente,
            Boolean tieneDatosFiscales,
            Date fechaRegistroDesde,
            Date fechaRegistroHasta
    ) {
        return (Root<Cliente> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Filtro base: Solo clientes POS
            predicates.add(cb.equal(root.get("registrationChannel"), OrderChannel.POS));

            // 1. Búsqueda por texto (nombre, apellido, teléfono, RFC, razón social)
            if (searchTerm != null && !searchTerm.trim().isEmpty()) {
                String pattern = "%" + searchTerm.toLowerCase().trim() + "%";

                // LEFT JOIN con posInfo para búsqueda en RFC y razón social
                Join<Cliente, ClientePosInfo> posInfoJoin = root.join("posInfo", JoinType.LEFT);

                Predicate pNombre = cb.like(cb.lower(root.get("nombre")), pattern);
                Predicate pApellido = cb.like(cb.lower(root.get("apellido")), pattern);
                Predicate pTelefono = cb.like(root.get("telefono"), "%" + searchTerm.trim() + "%");
                Predicate pRfc = cb.like(cb.lower(posInfoJoin.get("rfc")), pattern);
                Predicate pRazonSocial = cb.like(cb.lower(posInfoJoin.get("razonSocial")), pattern);

                predicates.add(cb.or(pNombre, pApellido, pTelefono, pRfc, pRazonSocial));
                query.distinct(true);
            }

            // 2. Filtro por categoría
            if (categoriaId != null) {
                Join<Cliente, ClientePosInfo> posInfoJoin = root.join("posInfo", JoinType.INNER);
                predicates.add(cb.equal(posInfoJoin.get("categoria").get("id"), categoriaId));
            }

            // 3. Filtro por estado activo
            if (activo != null) {
                predicates.add(cb.equal(root.get("activo"), activo));
            }

            // 4. Filtro por cliente frecuente
            if (esFrecuente != null) {
                Join<Cliente, ClientePosInfo> posInfoJoin = root.join("posInfo", JoinType.INNER);
                predicates.add(cb.equal(posInfoJoin.get("esFrecuente"), esFrecuente));
            }

            // 5. Filtro por datos fiscales
            // Un cliente tiene datos fiscales si su RFC no es nulo, no está vacío y no es el genérico
            if (tieneDatosFiscales != null) {
                Join<Cliente, ClientePosInfo> posInfoJoin = root.join("posInfo", JoinType.INNER);
                Path<String> rfcPath = posInfoJoin.get("rfc");

                if (tieneDatosFiscales) {
                    // Tiene datos fiscales válidos
                    predicates.add(cb.and(
                            cb.isNotNull(rfcPath),
                            cb.notEqual(rfcPath, ""),
                            cb.notEqual(rfcPath, "XAXX010101000")
                    ));
                } else {
                    // NO tiene datos fiscales válidos
                    predicates.add(cb.or(
                            cb.isNull(rfcPath),
                            cb.equal(rfcPath, ""),
                            cb.equal(rfcPath, "XAXX010101000")
                    ));
                }
            }

            // 6. Filtro por rango de fechas
            if (fechaRegistroDesde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaRegistro"), fechaRegistroDesde));
            }
            if (fechaRegistroHasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaRegistro"), fechaRegistroHasta));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    // =======================================================================
    // BUILDER PATTERN PARA CLIENTES POS (OPCIONAL - MÁS ELEGANTE)
    // =======================================================================

    /**
     * Builder para construcción fluida de filtros de clientes POS
     *
     * Uso:
     * Specification<Cliente> spec = ClienteSpecifications.posBuilder()
     *     .withSearchTerm("Juan")
     *     .withCategoria(3)
     *     .withActivo(true)
     *     .build();
     */
    public static class PosSpecBuilder {
        private String searchTerm;
        private Integer categoriaId;
        private Boolean activo;
        private Boolean esFrecuente;
        private Boolean tieneDatosFiscales;
        private Date fechaRegistroDesde;
        private Date fechaRegistroHasta;

        public PosSpecBuilder withSearchTerm(String searchTerm) {
            this.searchTerm = searchTerm;
            return this;
        }

        public PosSpecBuilder withCategoria(Integer categoriaId) {
            this.categoriaId = categoriaId;
            return this;
        }

        public PosSpecBuilder withActivo(Boolean activo) {
            this.activo = activo;
            return this;
        }

        public PosSpecBuilder withFrecuente(Boolean esFrecuente) {
            this.esFrecuente = esFrecuente;
            return this;
        }

        public PosSpecBuilder withDatosFiscales(Boolean tieneDatosFiscales) {
            this.tieneDatosFiscales = tieneDatosFiscales;
            return this;
        }

        public PosSpecBuilder withDateRange(Date desde, Date hasta) {
            this.fechaRegistroDesde = desde;
            this.fechaRegistroHasta = hasta;
            return this;
        }

        public Specification<Cliente> build() {
            return buildClientePosSpecification(
                    searchTerm,
                    categoriaId,
                    activo,
                    esFrecuente,
                    tieneDatosFiscales,
                    fechaRegistroDesde,
                    fechaRegistroHasta
            );
        }
    }

    /**
     * Crear builder para clientes POS
     */
    public static PosSpecBuilder posBuilder() {
        return new PosSpecBuilder();
    }

    // =======================================================================
    // ESPECIFICACIONES ATÓMICAS (REUTILIZABLES)
    // =======================================================================

    /**
     * Filtrar solo clientes de un canal específico
     */
    public static Specification<Cliente> hasChannel(OrderChannel channel) {
        return (root, query, cb) -> channel == null
                ? cb.conjunction()
                : cb.equal(root.get("registrationChannel"), channel);
    }

    /**
     * Filtrar por estado activo
     */
    public static Specification<Cliente> isActive(Boolean activo) {
        return (root, query, cb) -> activo == null
                ? cb.conjunction()
                : cb.equal(root.get("activo"), activo);
    }

    /**
     * Filtrar por rango de fechas de registro
     */
    public static Specification<Cliente> registeredBetween(Date desde, Date hasta) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (desde != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaRegistro"), desde));
            }
            if (hasta != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaRegistro"), hasta));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Filtrar clientes CON compras
     */
    public static Specification<Cliente> hasOrders() {
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Pedido> subRoot = subquery.from(Pedido.class);
            subquery.select(cb.count(subRoot.get("id")));
            subquery.where(cb.equal(subRoot.get("cliente"), root));
            return cb.greaterThan(subquery, 0L);
        };
    }

    /**
     * Filtrar clientes SIN compras
     */
    public static Specification<Cliente> withoutOrders() {
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Pedido> subRoot = subquery.from(Pedido.class);
            subquery.select(cb.count(subRoot.get("id")));
            subquery.where(cb.equal(subRoot.get("cliente"), root));
            return cb.equal(subquery, 0L);
        };
    }
}