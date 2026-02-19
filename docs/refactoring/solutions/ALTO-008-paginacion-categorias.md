# 🟡 ALTO #008: Falta Paginación en Endpoint /categorias/all

## Problema
```java
// CategoriaController.java
@GetMapping("/categorias/all")
public ResponseEntity<List<CategoriaDto>> showAllList() {
    List<CategoriaDto> categorias = categoriaService.listAll();
    // ❌ Sin paginación - devuelve TODO
    return ResponseEntity.ok(categorias);
}
```

## Impacto
- Con 10,000 categorías, devuelve todas en memoria
- Posible OutOfMemoryError
- Respuestas lentas (segundos)
- Posible vector de DoS

---

## Solución Completa

### 1. Mantener Endpoint Legacy + Agregar Paginado

```java
// CategoriaController.java
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    // ✅ NUEVO: Endpoint paginado (preferido)
    @GetMapping("/categorias")
    public ResponseEntity<Page<CategoriaDto>> getCategoriasPaginadas(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "nombre,asc") String[] sort) {
        
        // Límite de seguridad
        if (size > 100) {
            size = 100;
        }
        
        Pageable pageable = PageRequest.of(page, size, parseSort(sort));
        Page<CategoriaDto> categorias = categoriaService.findAll(pageable);
        
        return ResponseEntity.ok(categorias);
    }

    // ✅ LEGACY: Mantener para compatibilidad (deprecado)
    @Deprecated
    @GetMapping("/categorias/all")
    public ResponseEntity<List<CategoriaDto>> showAllList() {
        // Agregar límite para evitar OOM
        List<CategoriaDto> categorias = categoriaService.listAll(1000);
        
        // Header indicando deprecación
        return ResponseEntity.ok()
            .header("X-Deprecated", "true")
            .header("X-Deprecated-Message", "Use GET /api/v1/categorias with pagination")
            .body(categorias);
    }

    // ✅ NUEVO: Endpoint para selects/combos (solo id y nombre)
    @GetMapping("/categorias/options")
    public ResponseEntity<List<CategoriaOptionDto>> getCategoriasOptions() {
        // Devuelve solo id y nombre (ligero)
        return ResponseEntity.ok(categoriaService.listOptions());
    }

    private Sort parseSort(String[] sort) {
        if (sort.length == 2) {
            return Sort.by(Sort.Direction.fromString(sort[1]), sort[0]);
        }
        return Sort.by("nombre").ascending();
    }
}
```

### 2. Actualizar CategoriaService

```java
// CategoriaService.java
public interface CategoriaService {
    
    // Paginado
    Page<CategoriaDto> findAll(Pageable pageable);
    
    // Legacy con límite
    List<CategoriaDto> listAll(int limit);
    
    // Para selects (ligero)
    List<CategoriaOptionDto> listOptions();
    
    // Otros métodos...
}
```

### 3. Implementación del Servicio

```java
// CategoriaServiceImpl.java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final CategoriaMapper categoriaMapper;

    @Override
    public Page<CategoriaDto> findAll(Pageable pageable) {
        return categoriaRepository.findAll(pageable)
            .map(categoriaMapper::toDto);
    }

    @Override
    public List<CategoriaDto> listAll(int limit) {
        // Limitar resultados para evitar OOM
        return categoriaRepository.findAll(PageRequest.of(0, limit))
            .map(categoriaMapper::toDto)
            .getContent();
    }

    @Override
    public List<CategoriaOptionDto> listOptions() {
        // Proyección ligera
        return categoriaRepository.findAllOptions();
    }
}
```

### 4. Agregar Query Optimizada en Repository

```java
// CategoriaRepository.java
public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

    // Proyección ligera para selects
    @Query("SELECT new com.eduardo.ecommerce.model.dto.CategoriaOptionDto(c.id, c.nombre) " +
           "FROM Categoria c ORDER BY c.nombre")
    List<CategoriaOptionDto> findAllOptions();

    // Con filtro de activos
    Page<Categoria> findByActivoTrue(Pageable pageable);
}
```

### 5. Crear DTO Ligero para Options

```java
// CategoriaOptionDto.java
package com.eduardo.ecommerce.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoriaOptionDto {
    private Integer id;
    private String nombre;
}
```

### 6. Respuesta Paginada Ejemplo

```json
// GET /api/v1/categorias?page=0&size=10&sort=nombre,asc

{
  "content": [
    { "id": 1, "nombre": "Electrónica", "descripcion": "...", "activo": true },
    { "id": 2, "nombre": "Ropa", "descripcion": "...", "activo": true }
  ],
  "pageable": {
    "sort": { "sorted": true, "unsorted": false, "empty": false },
    "pageNumber": 0,
    "pageSize": 10,
    "offset": 0,
    "paged": true,
    "unpaged": false
  },
  "totalElements": 150,
  "totalPages": 15,
  "last": false,
  "first": true,
  "size": 10,
  "number": 0,
  "numberOfElements": 10,
  "empty": false
}
```

---

## Breaking Changes para Frontend

### Antes (Legacy)
```javascript
// Frontend actual
const response = await fetch('/api/v1/categorias/all');
const categorias = await response.json(); // Array directo
```

### Después (Nuevo)
```javascript
// Opción 1: Migrar a paginado
const response = await fetch('/api/v1/categorias?page=0&size=100');
const data = await response.json();
const categorias = data.content; // ⚠️ Cambio: .content

// Opción 2: Usar endpoint options para combos
const response = await fetch('/api/v1/categorias/options');
const options = await response.json(); // [{id, nombre}]
```

### Guía de Migración para Frontend

| Uso Actual | Nuevo Endpoint | Cambio Requerido |
|------------|----------------|------------------|
| Listar en tabla | `/categorias?page=X&size=Y` | Usar `.content` |
| Select/Combo | `/categorias/options` | Solo id y nombre |
| Autocomplete | `/categorias?search=X` | Agregar filtro |

---

## Test de Validación

```java
@WebMvcTest(CategoriaController.class)
class CategoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CategoriaService categoriaService;

    @Test
    void getCategoriasPaginadas_DebeRetornarPagina() throws Exception {
        // Arrange
        Page<CategoriaDto> page = new PageImpl<>(
            List.of(new CategoriaDto(1, "Test", "Desc", true)),
            PageRequest.of(0, 10),
            1
        );
        when(categoriaService.findAll(any(Pageable.class))).thenReturn(page);

        // Act & Assert
        mockMvc.perform(get("/api/v1/categorias")
                .param("page", "0")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void getCategoriasPaginadas_DebeLimitarSize() throws Exception {
        // Intentar pedir 1000 items
        mockMvc.perform(get("/api/v1/categorias")
                .param("page", "0")
                .param("size", "1000"))
            .andExpect(status().isOk());

        // Verificar que se limitó a 100
        verify(categoriaService).findAll(argThat(pageable -> 
            pageable.getPageSize() <= 100
        ));
    }

    @Test
    void showAllList_DebeRetornarDeprecatedHeader() throws Exception {
        when(categoriaService.listAll(anyInt())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/categorias/all"))
            .andExpect(status().isOk())
            .andExpect(header().exists("X-Deprecated"));
    }

    @Test
    void getCategoriasOptions_DebeRetornarListaLigera() throws Exception {
        when(categoriaService.listOptions()).thenReturn(
            List.of(new CategoriaOptionDto(1, "Test"))
        );

        mockMvc.perform(get("/api/v1/categorias/options"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].nombre").value("Test"))
            .andExpect(jsonPath("$[0].descripcion").doesNotExist()); // No existe
    }
}
```

---

## Pasos de Implementación

1. [ ] Crear CategoriaOptionDto
2. [ ] Agregar método `findAllOptions()` al Repository
3. [ ] Actualizar CategoriaService con nuevos métodos
4. [ ] Modificar CategoriaController con endpoints paginados
5. [ ] Agregar header de deprecación al endpoint `/all`
6. [ ] Documentar breaking changes para frontend
7. [ ] Actualizar Swagger/OpenAPI
8. [ ] Tests

---

## Estimación: 1 hora

**Desglose:**
- Crear DTO y Repository: 15 min
- Actualizar Service y Controller: 20 min
- Tests: 15 min
- Documentación frontend: 10 min

