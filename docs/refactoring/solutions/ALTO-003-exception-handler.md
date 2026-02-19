# 🟡 ALTO #003: Handler para ResourceConflictException

## Problema
```java
// GlobalExceptionHandler.java - Falta handler para 409 Conflict
// ResourceConflictException devuelve 500 en vez de 409
```

## Solución

### GlobalExceptionHandler.java - Agregar handler
```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ... handlers existentes ...

    /**
     * Conflictos de recursos (stock insuficiente, registros duplicados, etc.)
     * HTTP 409 Conflict
     */
    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<ApiResponse> handleResourceConflictException(
            ResourceConflictException ex, WebRequest request) {

        ApiResponse apiResponse = new ApiResponse(
                ex.getMessage(),
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.CONFLICT);
    }

    /**
     * Errores de validación de datos (integridad, constraints)
     * HTTP 422 Unprocessable Entity
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException ex, WebRequest request) {

        String message = "Error de integridad de datos";
        if (ex.getCause() instanceof ConstraintViolationException) {
            message = "Violación de restricción: el dato ya existe o viola una regla de negocio";
        }

        ApiResponse apiResponse = new ApiResponse(message, request.getDescription(false));
        return new ResponseEntity<>(apiResponse, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    /**
     * Timeout de lock pesimista
     * HTTP 503 Service Unavailable (temporalmente ocupado)
     */
    @ExceptionHandler(CannotAcquireLockException.class)
    public ResponseEntity<ApiResponse> handleLockTimeout(
            CannotAcquireLockException ex, WebRequest request) {

        ApiResponse apiResponse = new ApiResponse(
                "El recurso está temporalmente ocupado. Intente nuevamente.",
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
```

## Imports necesarios
```java
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.hibernate.exception.ConstraintViolationException;
```

## Estimación: 1 hora

