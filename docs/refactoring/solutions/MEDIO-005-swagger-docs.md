# 🟢 MEDIO #005: Documentación Swagger/OpenAPI

## Problema
- springdoc está en pom.xml pero controllers no tienen anotaciones
- Swagger UI funciona pero sin descripciones útiles

## Solución

### 1. Configurar OpenAPI Bean
```java
package com.eduardo.ecommerce.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("API Ecommerce Omnicanal")
                .version("1.0.0")
                .description("API REST para sistema de comercio electrónico con soporte Online y POS")
                .contact(new Contact()
                    .name("Soporte Técnico")
                    .email("soporte@ecommerce.com"))
                .license(new License()
                    .name("Privado")
                    .url("https://ecommerce.com/terms")))
            .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
            .components(new Components()
                .addSecuritySchemes("Bearer Authentication",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Ingrese el token JWT sin el prefijo 'Bearer '")));
    }
}
```

### 2. Anotar Controllers (Ejemplo ProductoController)
```java
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Productos", description = "Gestión de catálogo de productos")
public class ProductoController {

    @Operation(
        summary = "Listar productos",
        description = "Obtiene lista paginada de productos activos",
        responses = {
            @ApiResponse(responseCode = "200", description = "Lista obtenida exitosamente"),
            @ApiResponse(responseCode = "404", description = "No hay productos")
        }
    )
    @GetMapping("/productos")
    public ResponseEntity<MensajeResponse> showAll(
            @Parameter(description = "Número de página (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Elementos por página") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Campo para ordenar") @RequestParam(defaultValue = "id") String sortBy,
            @Parameter(description = "Filtrar por categoría") @RequestParam(required = false) Integer categoriaId
    ) {
        // ... código existente
    }

    @Operation(
        summary = "Crear producto",
        description = "Crea un nuevo producto en el catálogo (solo admins)",
        security = @SecurityRequirement(name = "Bearer Authentication")
    )
    @PostMapping("/admin/productos")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'PRODUCT_MANAGER')")
    public ResponseEntity<?> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Datos del producto a crear",
                required = true
            )
            @RequestBody @Valid ProductoDto productoDto
    ) {
        // ... código existente
    }
}
```

### 3. application.properties
```properties
# Swagger/OpenAPI
springdoc.api-docs.path=/api-docs
springdoc.swagger-ui.path=/swagger-ui.html
springdoc.swagger-ui.operationsSorter=method
springdoc.swagger-ui.tagsSorter=alpha
springdoc.swagger-ui.disable-swagger-default-url=true
```

### 4. Imports necesarios
```java
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
```

## Acceso
- Swagger UI: http://localhost:8090/swagger-ui.html
- OpenAPI JSON: http://localhost:8090/api-docs

## Estimación: 4 horas (todos los controllers)

