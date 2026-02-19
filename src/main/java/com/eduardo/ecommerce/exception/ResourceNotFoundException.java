package com.eduardo.ecommerce.exception;


import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends RuntimeException {

    private final String resourceName;
    private final String fieldName;
    private final Object fieldValue;

    // Cuando se especifica el campo y valor (ej: id=5)
    public ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue) {
        super(String.format("%s no fue encontrado con %s = '%s'", resourceName, fieldName, fieldValue));
        this.resourceName = resourceName;
        this.fieldName = fieldName;
        this.fieldValue = fieldValue;
    }

    // Cuando no hay registros del recurso (ej: no hay clientes)
    public ResourceNotFoundException(String resourceName) {
        super(String.format("No hay registros de %s en el sistema", resourceName));
        this.resourceName = resourceName;
        this.fieldName = null;
        this.fieldValue = null;
    }

    // Getters opcionales (útiles si alguna vez expones detalles en la respuesta)
    public String getResourceName() { return resourceName; }
    public String getFieldName() { return fieldName; }
    public Object getFieldValue() { return fieldValue; }
}

