# 🟡 ALTO #002: Resolver Queries N+1

## Problema
```java
// Al listar clientes, cada acceso a usuario/pedidos genera queries adicionales
// Con 100 clientes = 101 queries (1 principal + 100 para relaciones)
```

## Solución

### 1. Crear EntityGraph en ClienteRepository
```java
@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Integer>, JpaSpecificationExecutor<Cliente> {

    // Query optimizada con JOIN FETCH
    @EntityGraph(attributePaths = {"usuario", "posInfo"})
    @Query("SELECT c FROM Cliente c WHERE c.id = :id")
    Optional<Cliente> findByIdWithRelations(@Param("id") Integer id);

    // Para listados, usar Specification con EntityGraph
    @Override
    @EntityGraph(attributePaths = {"usuario"})
    Page<Cliente> findAll(Specification<Cliente> spec, Pageable pageable);
}
```

### 2. Usar @BatchSize en Entidad
```java
// Cliente.java
@OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
@JsonManagedReference("cliente-pedidos")
@Builder.Default
@BatchSize(size = 20) // Carga pedidos en batches de 20
private Set<Pedido> pedidos = new HashSet<>();
```

### 3. Configurar default_batch_fetch_size global
```properties
# application.properties
spring.jpa.properties.hibernate.default_batch_fetch_size=20
```

### 4. Para queries específicas, usar JOIN FETCH en JPQL
```java
@Query("SELECT DISTINCT c FROM Cliente c " +
       "LEFT JOIN FETCH c.usuario " +
       "LEFT JOIN FETCH c.posInfo " +
       "WHERE c.registrationChannel = :channel")
List<Cliente> findAllByChannelWithRelations(@Param("channel") OrderChannel channel);
```

## Verificación
```java
// Habilitar logging de SQL para verificar
spring.jpa.show-sql=true
// Verificar que solo hay 1-2 queries en vez de N+1
```

## Estimación: 3 horas

