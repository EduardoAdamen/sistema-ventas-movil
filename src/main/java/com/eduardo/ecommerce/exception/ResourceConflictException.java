package com.eduardo.ecommerce.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Excepción personalizada para indicar conflictos lógicos o de integridad de datos.
 * Por ejemplo, intentar eliminar un cliente que tiene pedidos asociados.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class ResourceConflictException extends RuntimeException {

    public ResourceConflictException(String message) {
        super(message);
    }

    public ResourceConflictException(String resourceName, String reason) {
        super(String.format("Conflicto al procesar el recurso '%s': %s", resourceName, reason));
    }



    public ResourceConflictException(String message, Throwable cause) {
        super(message, cause);
    }

    public ResourceConflictException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("Conflicto con %s: %s='%s'", resourceName, fieldName, fieldValue));
    }
}
