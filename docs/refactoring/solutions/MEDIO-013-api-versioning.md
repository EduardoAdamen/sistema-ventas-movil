# 🟢 MEDIO #013: Versionamiento de API

## Problema
```java
@RequestMapping("/api/v1/...")
// ✓ Bien: Ya usa v1
// ❌ Pero no hay estrategia de deprecación
// ❌ No hay documentación de política de versiones
```

## Impacto
- Sin plan claro para cambios breaking
- Clientes no saben cuándo migrar
- Riesgo de romper integraciones

---

## Solución

### 1. Documentar Política de Versiones

Crear archivo `/docs/API-VERSIONING.md`:

```markdown
# Política de Versionamiento de API

## Versión Actual: v1

## Estrategia de Versionamiento

Usamos **versionamiento por URL**: `/api/v1/`, `/api/v2/`, etc.

### Cuándo incrementamos versión mayor (v1 → v2)

- Cambios en estructura de respuesta existente
- Eliminación de campos
- Cambio de tipo de datos de campos
- Eliminación de endpoints

### Cambios sin nueva versión (backward compatible)

- Agregar nuevos endpoints
- Agregar campos opcionales a respuestas
- Agregar parámetros opcionales a requests
- Corrección de bugs

## Ciclo de Vida de Versiones

| Estado | Descripción | Duración |
|--------|-------------|----------|
| Current | Versión activa recomendada | Indefinida |
| Deprecated | Funcional pero no recomendada | 6 meses |
| Sunset | Deshabilitada | - |

## Headers de Deprecación

Cuando un endpoint está deprecado, incluimos:

```
Deprecation: true
Sunset: Sat, 01 Jun 2027 00:00:00 GMT
Link: </api/v2/resource>; rel="successor-version"
```

## Política de Soporte

- **v1**: Current (activa)
- Nuevas versiones: Anunciadas con 3 meses de anticipación
- Versiones deprecadas: Soporte por 6 meses adicionales
```

### 2. Interceptor para Headers de Deprecación

```java
// ApiVersionInterceptor.java
package com.eduardo.ecommerce.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class ApiVersionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, 
                            HttpServletResponse response, 
                            Object handler) {
        
        String path = request.getRequestURI();
        
        // Agregar header de versión actual
        response.setHeader("X-API-Version", "v1");
        
        // Si hay endpoints deprecados, marcarlos
        if (isDeprecatedEndpoint(path)) {
            response.setHeader("Deprecation", "true");
            response.setHeader("Sunset", "Sat, 01 Jun 2027 00:00:00 GMT");
            response.setHeader("X-Deprecation-Notice", 
                "Este endpoint será removido. Use la nueva versión.");
        }
        
        return true;
    }

    private boolean isDeprecatedEndpoint(String path) {
        // Lista de endpoints deprecados
        return path.contains("/categorias/all"); // Ejemplo
    }
}
```

### 3. Registrar Interceptor

```java
// WebConfig.java
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ApiVersionInterceptor apiVersionInterceptor;

    public WebConfig(ApiVersionInterceptor apiVersionInterceptor) {
        this.apiVersionInterceptor = apiVersionInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(apiVersionInterceptor)
            .addPathPatterns("/api/**");
    }
}
```

### 4. Anotación para Deprecación (Opcional)

```java
// DeprecatedEndpoint.java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DeprecatedEndpoint {
    String since() default "";
    String sunsetDate() default "";
    String successor() default "";
    String message() default "Este endpoint está deprecado";
}

// Uso en controller
@DeprecatedEndpoint(
    since = "2026-01",
    sunsetDate = "2027-06-01",
    successor = "/api/v1/categorias",
    message = "Use el endpoint paginado"
)
@GetMapping("/categorias/all")
public ResponseEntity<List<CategoriaDto>> showAllList() {
    // ...
}
```

---

## Ejemplo de Respuesta con Headers

```http
HTTP/1.1 200 OK
X-API-Version: v1
Content-Type: application/json

{
  "data": [...]
}
```

Para endpoint deprecado:
```http
HTTP/1.1 200 OK
X-API-Version: v1
Deprecation: true
Sunset: Sat, 01 Jun 2027 00:00:00 GMT
X-Deprecation-Notice: Use GET /api/v1/categorias con paginación
Content-Type: application/json

{
  "data": [...]
}
```

---

## Pasos de Implementación

1. [ ] Crear documentación de política de versiones
2. [ ] Crear ApiVersionInterceptor
3. [ ] Registrar en WebConfig
4. [ ] Marcar endpoints deprecados existentes
5. [ ] Actualizar Swagger/OpenAPI con información de versiones

---

## Estimación: 1 hora

