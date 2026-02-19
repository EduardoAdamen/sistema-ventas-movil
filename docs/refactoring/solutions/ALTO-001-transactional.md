# 🟡 ALTO #001: Falta @Transactional en Múltiples Métodos de Servicio

## Problema
```java
// Varios servicios tienen métodos sin @Transactional
// O métodos de lectura sin readOnly = true

// UsuarioServiceImpl.java - mapToDto no está envuelto en transacción
// CarritoServiceImpl.java - acceso a lazy loading puede fallar
```

## Impacto
- Inconsistencias de datos en operaciones de escritura
- LazyInitializationException en operaciones de lectura fuera de transacción
- Performance subóptima (cada query abre/cierra conexión)

---

## Solución Completa

### 1. Auditar Todos los Servicios

**Regla general:**
- Métodos que ESCRIBEN: `@Transactional`
- Métodos que SOLO LEEN: `@Transactional(readOnly = true)`

### 2. Ejemplo: UsuarioServiceImpl

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // ✅ Por defecto, todos son lectura
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    
    // ✅ Hereda readOnly = true del nivel de clase
    @Override
    public UsuarioDto findByEmail(String email) {
        return usuarioRepository.findByEmail(email)
            .map(this::mapToDto)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }
    
    @Override
    public List<UsuarioDto> findAll() {
        return usuarioRepository.findAll().stream()
            .map(this::mapToDto)
            .collect(Collectors.toList());
    }
    
    // ✅ Sobrescribe con transacción de escritura
    @Override
    @Transactional // Sin readOnly = permite escritura
    public UsuarioDto create(UsuarioDto dto) {
        Usuario usuario = mapToEntity(dto);
        usuario.setPassword(passwordEncoder.encode(dto.getPassword()));
        return mapToDto(usuarioRepository.save(usuario));
    }
    
    @Override
    @Transactional
    public UsuarioDto update(Integer id, UsuarioDto dto) {
        Usuario usuario = usuarioRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        
        updateFields(usuario, dto);
        return mapToDto(usuarioRepository.save(usuario));
    }
    
    @Override
    @Transactional
    public void delete(Integer id) {
        if (!usuarioRepository.existsById(id)) {
            throw new ResourceNotFoundException("Usuario no encontrado");
        }
        usuarioRepository.deleteById(id);
    }
    
    @Override
    @Transactional
    public void resetPassword(String email, String newPassword) {
        Usuario usuario = usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        
        usuario.setPassword(passwordEncoder.encode(newPassword));
        usuarioRepository.save(usuario);
    }
}
```

### 3. Ejemplo: CarritoServiceImpl

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CarritoServiceImpl implements CarritoService {

    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;
    
    // ✅ Lectura con readOnly
    @Override
    public CarritoDto findByClienteId(Integer clienteId) {
        return carritoRepository.findByClienteId(clienteId)
            .map(this::mapToDto)
            .orElseGet(CarritoDto::new);
    }
    
    // ✅ Escritura - requiere transacción
    @Override
    @Transactional
    public CarritoDto agregarItem(Integer clienteId, Integer productoId, Integer cantidad) {
        Carrito carrito = carritoRepository.findByClienteId(clienteId)
            .orElseGet(() -> crearCarritoVacio(clienteId));
        
        Producto producto = productoRepository.findById(productoId)
            .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
        
        // Validar stock
        if (producto.getStock() < cantidad) {
            throw new BadRequestException("Stock insuficiente");
        }
        
        carrito.agregarItem(producto, cantidad);
        return mapToDto(carritoRepository.save(carrito));
    }
    
    // ✅ Escritura
    @Override
    @Transactional
    public void vaciarCarrito(Integer clienteId) {
        Carrito carrito = carritoRepository.findByClienteId(clienteId)
            .orElseThrow(() -> new ResourceNotFoundException("Carrito no encontrado"));
        
        carrito.getItems().clear();
        carritoRepository.save(carrito);
    }
}
```

### 4. Ejemplo: PedidoServiceImpl (Operación Crítica)

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PedidoServiceImpl implements PedidoService {

    // ✅ CRÍTICO: Operación que modifica múltiples tablas
    @Override
    @Transactional(
        rollbackFor = Exception.class, // Rollback en cualquier excepción
        isolation = Isolation.READ_COMMITTED, // Evita dirty reads
        timeout = 30 // Timeout de 30 segundos
    )
    public PedidoDto crearPedido(CrearPedidoDto dto, Integer clienteId) {
        // 1. Validar carrito
        Carrito carrito = validarCarrito(clienteId);
        
        // 2. Validar stock (con bloqueo pesimista)
        validarYReservarStock(carrito);
        
        // 3. Crear pedido
        Pedido pedido = crearPedidoDesdeCarrito(carrito, dto);
        
        // 4. Vaciar carrito
        carrito.getItems().clear();
        carritoRepository.save(carrito);
        
        // 5. Guardar pedido
        pedido = pedidoRepository.save(pedido);
        
        // Si algo falla aquí, TODO se revierte automáticamente
        return mapToDto(pedido);
    }
    
    // ✅ Lectura paginada
    @Override
    public Page<PedidoResumenDto> findByClienteId(Integer clienteId, Pageable pageable) {
        return pedidoRepository.findByClienteId(clienteId, pageable)
            .map(this::mapToResumenDto);
    }
    
    // ✅ Cambio de estado con auditoría
    @Override
    @Transactional
    public PedidoDto cambiarEstado(Integer pedidoId, EstadoPedido nuevoEstado, String motivo) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
            .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));
        
        EstadoPedido estadoAnterior = pedido.getEstado();
        
        // Validar transición de estado
        validarTransicionEstado(estadoAnterior, nuevoEstado);
        
        pedido.setEstado(nuevoEstado);
        pedido.setFechaActualizacion(LocalDateTime.now());
        
        // Registrar auditoría (si existe)
        registrarCambioEstado(pedido, estadoAnterior, nuevoEstado, motivo);
        
        return mapToDto(pedidoRepository.save(pedido));
    }
}
```

---

## Servicios a Revisar

| Servicio | Necesita Revisión | Prioridad |
|----------|-------------------|-----------|
| UsuarioServiceImpl | ✅ Sí | Alta |
| ClienteServiceImpl | ✅ Sí | Alta |
| PedidoServiceImpl | ✅ Sí | Crítica |
| PedidoTxService | ✅ Verificar | Crítica |
| CarritoServiceImpl | ✅ Sí | Alta |
| ProductoServiceImpl | ✅ Sí | Media |
| CategoriaServiceImpl | ✅ Sí | Baja |
| EmailServiceImpl | ❌ No (no usa BD) | - |
| FileStorageServiceImpl | ❌ No (no usa BD) | - |

---

## Pasos de Implementación

1. [ ] Agregar `@Transactional(readOnly = true)` a nivel de clase en TODOS los servicios
2. [ ] Marcar métodos de escritura con `@Transactional` (sin readOnly)
3. [ ] Agregar `rollbackFor = Exception.class` en operaciones críticas
4. [ ] Agregar timeout en operaciones que pueden ser lentas
5. [ ] Probar que LazyInitializationException no ocurre
6. [ ] Probar rollback en caso de error

---

## Test de Validación

```java
@SpringBootTest
@Transactional // Rollback automático después de cada test
class PedidoServiceTransactionalTest {

    @Autowired
    private PedidoService pedidoService;
    
    @Autowired
    private ProductoRepository productoRepository;
    
    @Test
    void crearPedido_DebeHacerRollback_SiFallaValidacion() {
        // Arrange
        Integer productoId = 1;
        Integer stockInicial = productoRepository.findById(productoId)
            .map(Producto::getStock).orElse(0);
        
        // Act & Assert - Forzar error
        assertThrows(BadRequestException.class, () -> {
            pedidoService.crearPedido(crearDtoInvalido(), 1);
        });
        
        // Verificar que el stock NO cambió (rollback exitoso)
        Integer stockFinal = productoRepository.findById(productoId)
            .map(Producto::getStock).orElse(0);
        
        assertEquals(stockInicial, stockFinal, 
            "El stock no debe cambiar si la transacción falla");
    }
    
    @Test
    void findByClienteId_NoDebeLanzarLazyException() {
        // Act - No debe lanzar LazyInitializationException
        Page<PedidoResumenDto> pedidos = pedidoService.findByClienteId(
            1, PageRequest.of(0, 10));
        
        // Assert
        assertNotNull(pedidos);
        // Acceder a propiedades lazy debe funcionar dentro de la transacción
        pedidos.forEach(p -> {
            assertNotNull(p.getEstado());
            assertNotNull(p.getTotal());
        });
    }
}
```

---

## Estimación: 2 horas

**Desglose:**
- Auditar servicios: 30 min
- Agregar anotaciones: 45 min
- Tests: 30 min
- Code review: 15 min

