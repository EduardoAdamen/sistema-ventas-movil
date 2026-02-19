# 🔴 CRÍTICO #001: Secrets Hardcodeados

## Problema
```properties
# application.properties - PELIGROSO
spring.datasource.password=admineduardox624
app.jwt-secret=TWtTZWNyZXRKV1QyMDI0...
```

## Solución

### 1. Crear application-dev.properties (solo local)
```properties
# DESARROLLO LOCAL - NO COMMITEAR
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:local_password}
app.jwt-secret=${JWT_SECRET:devSecretKeyBase64Encoded123456789012345678901234}
```

### 2. Modificar application.properties
```properties
# Usar variables de entorno
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
app.jwt-secret=${JWT_SECRET}
```

### 3. Crear .env.example
```bash
# Copiar a .env y completar valores
DB_USERNAME=your_username
DB_PASSWORD=your_password
JWT_SECRET=your_base64_secret_at_least_32_chars
```

### 4. Agregar a .gitignore
```
.env
application-local.properties
```

## Pasos de Implementación
1. [ ] Crear .env.example
2. [ ] Modificar application.properties
3. [ ] Crear .gitignore actualizado
4. [ ] Documentar en README.md
5. [ ] Verificar que no hay secrets en git history

## Estimación: 2 horas

