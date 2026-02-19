package com.eduardo.ecommerce.exception;

import com.eduardo.ecommerce.model.payload.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // 🔹 Errores de validación (Bean Validation)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse> handleValidationExceptions(
            MethodArgumentNotValidException ex, WebRequest request) {

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String field = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            errors.put(field, message);
        });

        ApiResponse apiResponse = new ApiResponse(
                "Error de validación",
                errors.toString()
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.BAD_REQUEST);
    }

    // Recurso no encontrado
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse> handleResourceNotFoundException(
            ResourceNotFoundException ex, WebRequest request) {

        ApiResponse apiResponse = new ApiResponse(
                ex.getMessage(),
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.NOT_FOUND);
    }

    // Peticiones incorrectas (errores de datos)
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiResponse> handleBadRequestException(
            BadRequestException ex, WebRequest request) {

        ApiResponse apiResponse = new ApiResponse(
                ex.getMessage(),
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.BAD_REQUEST);
    }

    // ✅ ALTO-003 FIX: Conflictos de recursos (stock insuficiente, registros duplicados, etc.)
    // HTTP 409 Conflict
    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<ApiResponse> handleResourceConflictException(
            ResourceConflictException ex, WebRequest request) {

        ApiResponse apiResponse = new ApiResponse(
                ex.getMessage(),
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.CONFLICT);
    }

    // ✅ ALTO-003 FIX: Errores de validación de datos (integridad, constraints)
    // HTTP 422 Unprocessable Entity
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

    // ✅ ALTO-003 FIX: Timeout de lock pesimista
    // HTTP 503 Service Unavailable (temporalmente ocupado)
    @ExceptionHandler(CannotAcquireLockException.class)
    public ResponseEntity<ApiResponse> handleLockTimeout(
            CannotAcquireLockException ex, WebRequest request) {

        ApiResponse apiResponse = new ApiResponse(
                "El recurso está temporalmente ocupado. Intente nuevamente.",
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.SERVICE_UNAVAILABLE);
    }

    // ✅ MEDIO-012 FIX: Última línea de defensa - Exception genérica
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse> handleGeneralException(
            Exception ex, WebRequest request) {

        // Loggear el error completo para debugging
        log.error("Error no manejado: ", ex);

        // NO exponer detalles internos al usuario
        ApiResponse apiResponse = new ApiResponse(
                "Error interno del servidor. Contacte al administrador.",
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // Manejo de excepciones de base de datos
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiResponse> handleDatabaseExceptions(
            DataAccessException ex, WebRequest request) {

        ApiResponse apiResponse = new ApiResponse(
                "Error de base de datos: " + ex.getMessage(),
                request.getDescription(false)
        );

        // Log del error completo para análisis
        log.error("Error de base de datos", ex);

        return new ResponseEntity<>(apiResponse, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // ✅ MEDIO-012 FIX: Argumento ilegal (validaciones de negocio)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse> handleIllegalArgument(
            IllegalArgumentException ex, WebRequest request) {

        log.warn("Argumento ilegal: {}", ex.getMessage());

        ApiResponse apiResponse = new ApiResponse(
                ex.getMessage(),
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.BAD_REQUEST);
    }

    // ✅ MEDIO-012 FIX: Estado ilegal (operación no permitida en estado actual)
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse> handleIllegalState(
            IllegalStateException ex, WebRequest request) {

        log.warn("Estado ilegal: {}", ex.getMessage());

        ApiResponse apiResponse = new ApiResponse(
                ex.getMessage(),
                request.getDescription(false)
        );

        return new ResponseEntity<>(apiResponse, HttpStatus.CONFLICT);
    }
}
