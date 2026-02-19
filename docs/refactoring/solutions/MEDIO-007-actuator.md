# 🟢 MEDIO #007: Configurar Spring Boot Actuator

## Problema
- No hay endpoint /health para monitoreo
- No hay métricas expuestas
- Difícil diagnosticar problemas en producción

## Solución

### 1. Agregar dependencia (ya tienes starter, pero configurar)
```xml
<!-- pom.xml - Ya está incluido implícitamente, pero agregar si falta -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

### 2. Configurar application.properties
```properties
# ===============================================
# ACTUATOR - MONITOREO Y MÉTRICAS
# ===============================================

# Endpoints habilitados (producción: limitar a health e info)
management.endpoints.web.exposure.include=health,info,metrics,prometheus

# Base path para actuator
management.endpoints.web.base-path=/actuator

# Mostrar detalles de health (when-authorized para producción)
management.endpoint.health.show-details=when-authorized

# Info del aplicativo
management.info.env.enabled=true
info.app.name=Backend Ecommerce Omnicanal
info.app.description=API REST para sistema de comercio electrónico
info.app.version=1.0.0

# Health checks personalizados
management.health.db.enabled=true
management.health.diskspace.enabled=true
management.health.mail.enabled=true
```

### 3. Configurar Seguridad para Actuator
```java
// SecurityConfig.java - Agregar en authorizeHttpRequests
.requestMatchers("/actuator/health").permitAll()
.requestMatchers("/actuator/**").hasRole("SUPER_ADMIN")
```

### 4. Health Check Personalizado (Opcional)
```java
package com.eduardo.ecommerce.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class CustomHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        // Verificar servicios críticos
        boolean databaseOk = checkDatabase();
        boolean storageOk = checkStorage();

        if (databaseOk && storageOk) {
            return Health.up()
                    .withDetail("database", "OK")
                    .withDetail("storage", "OK")
                    .build();
        }

        return Health.down()
                .withDetail("database", databaseOk ? "OK" : "FAIL")
                .withDetail("storage", storageOk ? "OK" : "FAIL")
                .build();
    }

    private boolean checkDatabase() {
        // Implementar verificación de BD
        return true;
    }

    private boolean checkStorage() {
        // Verificar que directorio de uploads existe y es escribible
        return true;
    }
}
```

## Endpoints Disponibles
- `GET /actuator/health` - Estado de salud
- `GET /actuator/info` - Información del app
- `GET /actuator/metrics` - Métricas (requiere auth)

## Estimación: 1 hora

