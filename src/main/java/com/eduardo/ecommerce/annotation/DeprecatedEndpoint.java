package com.eduardo.ecommerce.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * MEDIO-013 FIX: Anotación para marcar endpoints deprecados
 *
 * Uso:
 * @DeprecatedEndpoint(
 *     since = "2026-02",
 *     sunsetDate = "2026-08-01",
 *     successor = "/api/v1/categorias",
 *     message = "Use el endpoint paginado"
 * )
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DeprecatedEndpoint {
    String since() default "";
    String sunsetDate() default "";
    String successor() default "";
    String message() default "Este endpoint está deprecado";
}
