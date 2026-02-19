# 🟢 MEDIO #012: Exception Genérica Catch en Controllers

## Problema
```java
// Varios controllers
} catch (Exception ex) {
    throw new BadRequestException("Error al crear usuario: " + ex.getMessage());
}
// ❌ Catch demasiado amplio - oculta errores específicos
// Convierte NullPointerException en BadRequest (incorrecto)
```

## Impacto
- Errores del sistema se enmascaran como errores del usuario
- Difícil debugging
- Respuestas HTTP incorrectas (500 vs 400)
- Información sensible puede filtrarse en mensajes

---

## Solución

### 1. Identificar Excepciones Específicas

```java
// ❌ ANTES - Catch genérico
@PostMapping
public ResponseEntity<?> create(@RequestBody @Valid UsuarioDto dto) {
    try {
        return ResponseEntity.ok(usuarioService.create(dto));
    } catch (Exception ex) {
        throw new BadRequestException("Error: " + ex.getMessage());
    }
}

// ✅ DESPUÉS - Excepciones específicas
@PostMapping
public ResponseEntity<UsuarioDto> create(@RequestBody @Valid UsuarioDto dto) {
    try {
        return ResponseEntity.ok(usuarioService.create(dto));
    } catch (DataIntegrityViolationException ex) {
        // Email duplicado, FK constraint, etc.
        throw new ResourceConflictException("El email ya está registrado");
    } catch (IllegalArgumentException ex) {
        // Validación de negocio fallida
        throw new BadRequestException(ex.getMessage());
    }
    // Otras excepciones las maneja GlobalExceptionHandler
}
```

### 2. Mejor Aún: Dejar que GlobalExceptionHandler Maneje Todo

```java
// ✅ MEJOR - Sin try-catch, delegar a GlobalExceptionHandler
@PostMapping
public ResponseEntity<UsuarioDto> create(@RequestBody @Valid UsuarioDto dto) {
    return ResponseEntity.ok(usuarioService.create(dto));
}
```

### 3. Actualizar GlobalExceptionHandler

```java
// GlobalExceptionHandler.java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // Excepciones de negocio ya definidas
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(BadRequestException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse.of(ex.getMessage()));
    }

    // ✅ AGREGAR: Violación de constraint de BD
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Violación de integridad de datos: {}", ex.getMessage());
        
        String mensaje = "Error de integridad de datos";
        
        // Detectar tipo específico de violación
        if (ex.getMessage() != null) {
            if (ex.getMessage().contains("email")) {
                mensaje = "El email ya está registrado";
            } else if (ex.getMessage().contains("unique")) {
                mensaje = "Ya existe un registro con estos datos";
            }
        }
        
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ErrorResponse.of(mensaje));
    }

    // ✅ AGREGAR: Argumento ilegal
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse.of(ex.getMessage()));
    }

    // ✅ AGREGAR: Estado ilegal (operación no permitida en estado actual)
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ErrorResponse.of(ex.getMessage()));
    }

    // ✅ Validación de @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(e -> e.getField() + ": " + e.getDefaultMessage())
            .collect(Collectors.toList());
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse.of("Errores de validación", errors));
    }

    // ✅ ÚLTIMA LÍNEA DE DEFENSA - Exception genérica
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        // Loggear el error completo para debugging
        log.error("Error no manejado: ", ex);
        
        // NO exponer detalles internos al usuario
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse.of("Error interno del servidor. Contacte al administrador."));
    }
}
```

### 4. DTO de Error Estandarizado

```java
// ErrorResponse.java
@Data
@Builder
public class ErrorResponse {
    private String message;
    private List<String> errors;
    private LocalDateTime timestamp;
    private String path;

    public static ErrorResponse of(String message) {
        return ErrorResponse.builder()
            .message(message)
            .timestamp(LocalDateTime.now())
            .build();
    }

    public static ErrorResponse of(String message, List<String> errors) {
        return ErrorResponse.builder()
            .message(message)
            .errors(errors)
            .timestamp(LocalDateTime.now())
            .build();
    }
}
```

---

## Búsqueda de Catch Genéricos

```bash
# Buscar catch(Exception) sospechosos
grep -rn "catch.*Exception.*ex" src/main/java/com/eduardo/ecommerce/controller/
grep -rn "catch.*Exception.*e)" src/main/java/com/eduardo/ecommerce/service/
```

---

## Pasos de Implementación

1. [ ] Actualizar GlobalExceptionHandler con handlers específicos
2. [ ] Crear/actualizar ErrorResponse DTO
3. [ ] Buscar y eliminar catch genéricos innecesarios en controllers
4. [ ] Mantener catch específicos donde tenga sentido
5. [ ] Tests de manejo de errores

---

## Estimación: 2 horas

