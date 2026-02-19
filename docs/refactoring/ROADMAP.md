# 🗺️ ROADMAP DE REFACTORIZACIÓN - Backend Ecommerce

> **Proyecto:** backend_ecommerce (Sistema Omnicanal)  
> **Fecha de creación:** 2026-02-08  
> **Versión:** 1.0  
> **Arquitecto:** Senior Spring Boot Architect

---

## 📊 RESUMEN EJECUTIVO

| Métrica | Valor |
|---------|-------|
| **Total Issues** | 35 |
| **Horas Estimadas** | 60 horas |
| **Sprints Requeridos** | 4 sprints (8 semanas) |
| **Desarrolladores Recomendados** | 1-2 |

### Distribución por Severidad

```
🔴 CRÍTICO:  8 issues  (16h) ████████░░░░░░░ 27%
🟡 ALTO:    12 issues  (24h) ████████████░░░ 40%
🟢 MEDIO:   15 issues  (20h) ██████████░░░░░ 33%
```

---

# 🚀 SPRINT 1: CRÍTICO - NO NEGOCIABLE
## Semanas 1-2 | 16 horas

> **🎯 Objetivo:** Sistema seguro y estable para producción
> **👥 Asignación:** 1 desarrollador senior
> **📋 Criterio de éxito:** 0 vulnerabilidades críticas de seguridad

### 📅 Semana 1 (8 horas)

#### Día 1-2: Secrets y Configuración (5 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| C-001 | Migrar secrets a variables de entorno | [CRITICO-001-secrets-hardcoded.md](./solutions/CRITICO-001-secrets-hardcoded.md) | 2h | ⬜ |
| C-002 | Remover email hardcoded en migración SQL | [CRITICO-002-email-hardcoded.md](./solutions/CRITICO-002-email-hardcoded.md) | 1h | ⬜ |
| C-003 | Configurar CORS para múltiples entornos | [CRITICO-003-cors-config.md](./solutions/CRITICO-003-cors-config.md) | 2h | ⬜ |

**Entregables:**
- [ ] Archivo `.env.example` creado
- [ ] `application.properties` usando `${VARIABLE}` 
- [ ] Perfil `application-prod.properties` creado
- [ ] CORS configurado dinámicamente

#### Día 3: Validaciones Financieras (3 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| C-004 | Agregar validación monto máximo en pedidos | [CRITICO-004-006-validaciones-financieras.md](./solutions/CRITICO-004-006-validaciones-financieras.md) | 1h | ⬜ |
| C-005 | Limitar rango de precio manual POS | [CRITICO-004-006-validaciones-financieras.md](./solutions/CRITICO-004-006-validaciones-financieras.md) | 1h | ⬜ |
| C-006 | Limitar descuento máximo a 50% (configurable) | [CRITICO-004-006-validaciones-financieras.md](./solutions/CRITICO-004-006-validaciones-financieras.md) | 1h | ⬜ |

**Entregables:**
- [ ] `MontoValidador.java` creado
- [ ] Límites configurables en `application.properties`
- [ ] Tests de validación de montos

---

### 📅 Semana 2 (8 horas)

#### Día 4-5: Seguridad de Endpoints (7 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| C-007 | Implementar Rate Limiting | [CRITICO-007-rate-limiting.md](./solutions/CRITICO-007-rate-limiting.md) | 4h | ⬜ |
| C-008 | Validación segura de archivos | [CRITICO-008-file-validation.md](./solutions/CRITICO-008-file-validation.md) | 3h | ⬜ |

**Entregables:**
- [ ] Dependencia Bucket4j configurada
- [ ] Rate limiting en `/login`, `/forgot-password`
- [ ] Whitelist de extensiones permitidas
- [ ] Validación de magic bytes de archivos
- [ ] Tests de seguridad de uploads

#### Día 6: Buffer y Review (1 hora)

- [ ] Code review de todos los cambios de seguridad
- [ ] Test de penetración básico
- [ ] Documentación actualizada

---

### ✅ CHECKLIST FIN DE SPRINT 1

```markdown
## Verificación de Seguridad

- [ ] `git grep -i "password" | grep -v "test"` → 0 resultados sensibles
- [ ] `git grep -i "secret" | grep -v "test"` → 0 resultados sensibles
- [ ] Rate limiting funcional en /api/v1/auth/**
- [ ] Uploads solo aceptan imágenes válidas
- [ ] CORS permite solo orígenes autorizados
- [ ] Montos de pedidos validados (min/max)
- [ ] Descuentos limitados al máximo configurado
```

---

# 🟡 SPRINT 2: ALTO - FUNCIONALIDAD
## Semanas 3-4 | 24 horas

> **🎯 Objetivo:** Performance y validaciones de negocio optimizadas
> **👥 Asignación:** 1-2 desarrolladores
> **📋 Criterio de éxito:** Tiempos de respuesta < 200ms, validaciones completas

### 📅 Semana 3 (12 horas)

#### Día 1-2: Performance y Queries (6 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| A-002 | Resolver queries N+1 en listados | [ALTO-002-n-plus-one.md](./solutions/ALTO-002-n-plus-one.md) | 3h | ⬜ |
| A-006 | Agregar índice en pedidos.fecha_creacion | [ALTO-006-indice-pedidos.md](./solutions/ALTO-006-indice-pedidos.md) | 1h | ⬜ |
| A-009 | Configurar Executor para @Async | [ALTO-009-executor-async.md](./solutions/ALTO-009-executor-async.md) | 2h | ⬜ |

**Entregables:**
- [ ] Queries optimizadas con JOIN FETCH
- [ ] Migración `V3__add_indexes.sql` creada
- [ ] `AsyncConfig.java` con ThreadPoolTaskExecutor

#### Día 3: Manejo de Errores (3 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| A-001 | Revisar @Transactional en servicios | [ALTO-001-transactional.md](./solutions/ALTO-001-transactional.md) | 2h | ⬜ |
| A-003 | Handler para ResourceConflictException | [ALTO-003-exception-handler.md](./solutions/ALTO-003-exception-handler.md) | 1h | ⬜ |

**Entregables:**
- [ ] Todos los métodos de escritura con `@Transactional`
- [ ] Métodos de lectura con `@Transactional(readOnly = true)`
- [ ] HTTP 409 para conflictos de concurrencia

#### Día 4: Validaciones de Seguridad (3 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| A-007 | Validación de complejidad de password | [ALTO-007-password-strength.md](./solutions/ALTO-007-password-strength.md) | 2h | ⬜ |
| A-005 | Validación stock no negativo | [ALTO-005-stock-negativo.md](./solutions/ALTO-005-stock-negativo.md) | 1h | ⬜ |

**Entregables:**
- [ ] `@StrongPassword` custom validator
- [ ] Regex: mayúscula, minúscula, número, especial
- [ ] `@Min(0)` en stock de productos

---

### 📅 Semana 4 (12 horas)

#### Día 5-6: Observabilidad y Auditoría (8 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| A-004 | Logging estructurado en pagos | [ALTO-004-logging-pagos.md](./solutions/ALTO-004-logging-pagos.md) | 2h | ⬜ |
| A-012 | Tabla de auditoría de pedidos | [ALTO-012-auditoria-pedidos.md](./solutions/ALTO-012-auditoria-pedidos.md) | 4h | ⬜ |
| A-010 | Timeout en operaciones de email | [ALTO-010-mail-timeout.md](./solutions/ALTO-010-mail-timeout.md) | 1h | ⬜ |
| A-008 | Paginación en /categorias/all | [ALTO-008-paginacion-categorias.md](./solutions/ALTO-008-paginacion-categorias.md) | 1h | ⬜ |

**Entregables:**
- [ ] `PedidoAuditoria` entity + migration
- [ ] Logging JSON con campos estructurados
- [ ] Mail timeout configurado (30s)
- [ ] Endpoint paginado (preservar `/all` legacy)

#### Día 7: Validaciones Finales (3 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| A-011 | Validación flexible de teléfono | [ALTO-011-telefono-validacion.md](./solutions/ALTO-011-telefono-validacion.md) | 1h | ⬜ |
| Buffer | Code review y testing | - | 2h | ⬜ |

---

### ✅ CHECKLIST FIN DE SPRINT 2

```markdown
## Verificación de Performance y Funcionalidad

- [ ] Query N+1 eliminadas (verificar con Hibernate statistics)
- [ ] Índices aplicados en producción
- [ ] @Transactional en todos los servicios
- [ ] Passwords nuevos requieren complejidad
- [ ] Auditoría de pedidos funcional
- [ ] Timeouts configurados para servicios externos
- [ ] Rate de errores 5xx < 1%
```

---

# 🟢 SPRINT 3-4: MEDIO - CALIDAD
## Semanas 5-8 | 20 horas

> **🎯 Objetivo:** Código mantenible, documentado y testeable
> **👥 Asignación:** 1 desarrollador
> **📋 Criterio de éxito:** Cobertura de tests > 60%, documentación API completa

### 📅 Semana 5-6: Refactorización y Documentación (12 horas)

#### Código Duplicado y Patrones (4.5 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| M-001 | Remover @CrossOrigin redundantes | [MEDIO-001-crossorigin-duplicado.md](./solutions/MEDIO-001-crossorigin-duplicado.md) | 0.5h | ⬜ |
| M-002 | Extraer AuthenticationHelper | [MEDIO-002-codigo-duplicado-cliente.md](./solutions/MEDIO-002-codigo-duplicado-cliente.md) | 1h | ⬜ |
| M-004 | Reemplazar System.out por Logger | [MEDIO-004-system-out.md](./solutions/MEDIO-004-system-out.md) | 0.5h | ⬜ |
| M-015 | Corregir @Data en entidades JPA | [MEDIO-015-lombok-data.md](./solutions/MEDIO-015-lombok-data.md) | 2h | ⬜ |
| M-009 | Estandarizar uso de @Builder | [MEDIO-009-builder-pattern.md](./solutions/MEDIO-009-builder-pattern.md) | 0.5h | ⬜ |

#### Configuración y Observabilidad (3 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| M-003 | Externalizar magic numbers | [MEDIO-003-magic-numbers.md](./solutions/MEDIO-003-magic-numbers.md) | 1h | ⬜ |
| M-007 | Configurar Spring Actuator | [MEDIO-007-actuator.md](./solutions/MEDIO-007-actuator.md) | 1h | ⬜ |
| M-008 | Habilitar compresión gzip | [MEDIO-008-compression.md](./solutions/MEDIO-008-compression.md) | 0.5h | ⬜ |
| M-011 | URL de reset desde config | [MEDIO-011-reset-url.md](./solutions/MEDIO-011-reset-url.md) | 0.5h | ⬜ |

#### Documentación API (4.5 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| M-005 | Documentar endpoints con OpenAPI | [MEDIO-005-swagger-docs.md](./solutions/MEDIO-005-swagger-docs.md) | 4h | ⬜ |
| M-013 | Documentar estrategia de versionamiento | [MEDIO-013-api-versioning.md](./solutions/MEDIO-013-api-versioning.md) | 0.5h | ⬜ |

---

### 📅 Semana 7-8: Testing y Optimización (8 horas)

#### Testing (6 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| M-006 | Tests de controllers | [MEDIO-006-tests.md](./solutions/MEDIO-006-tests.md) | 3h | ⬜ |
| M-006 | Tests de services | [MEDIO-006-tests.md](./solutions/MEDIO-006-tests.md) | 2h | ⬜ |
| M-006 | Tests de seguridad | [MEDIO-006-tests.md](./solutions/MEDIO-006-tests.md) | 1h | ⬜ |

#### Performance (2 horas)

| # | Tarea | Archivo Solución | Horas | Estado |
|---|-------|------------------|-------|--------|
| M-014 | Cache en dashboard/productos | [MEDIO-014-cache-dashboard.md](./solutions/MEDIO-014-cache-dashboard.md) | 1h | ⬜ |
| M-010 | Extensibilidad OrderChannel | [MEDIO-010-order-channel.md](./solutions/MEDIO-010-order-channel.md) | 0.5h | ⬜ |
| M-012 | Exceptions específicas vs genéricas | [MEDIO-012-exception-handling.md](./solutions/MEDIO-012-exception-handling.md) | 0.5h | ⬜ |

---

### ✅ CHECKLIST FIN DE SPRINT 3-4

```markdown
## Verificación de Calidad

- [ ] 0 warnings de compilación
- [ ] Cobertura de tests > 60%
- [ ] Swagger UI accesible en /swagger-ui.html
- [ ] Actuator /health respondiendo
- [ ] Respuestas comprimidas (gzip)
- [ ] Sin @Data en entidades JPA
- [ ] Sin código duplicado evidente
- [ ] Sin System.out.println en producción
```

---

# 📋 MATRIZ DE DEPENDENCIAS

```mermaid
graph TD
    A[C-001: Secrets] --> B[C-003: CORS]
    C[C-004/005/006: Validaciones] --> D[A-012: Auditoría]
    E[A-002: N+1] --> F[M-014: Cache]
    G[C-007: Rate Limiting] --> H[M-007: Actuator]
    I[M-015: @Data fix] --> J[A-002: N+1]
```

### Orden Recomendado de Ejecución

1. **C-001** → Debe hacerse PRIMERO (bloquea deploy)
2. **C-003** → Después de C-001 (usa misma configuración)
3. **C-004/005/006** → Independientes, paralelizables
4. **C-007/008** → Independientes, paralelizables
5. **M-015** → Antes de A-002 (evita problemas en queries)
6. **A-002** → Después de M-015
7. **Resto** → Sin dependencias críticas

---

# 🔄 MANTENIMIENTO CONTINUO

## Post-Sprint 4: Actividades Recurrentes

| Actividad | Frecuencia | Responsable |
|-----------|------------|-------------|
| Actualizar dependencias | Mensual | DevOps |
| Revisar logs de seguridad | Semanal | Security |
| Backup de auditoría | Diario | DBA |
| Performance profiling | Quincenal | Backend |
| Revisión de código | Por PR | Team |

---

# 📊 MÉTRICAS DE ÉXITO

## KPIs del Proyecto

| Métrica | Antes | Objetivo | Actual |
|---------|-------|----------|--------|
| Vulnerabilidades críticas | 8 | 0 | ⬜ |
| Tiempo respuesta p95 | ? | < 500ms | ⬜ |
| Cobertura de tests | ~5% | > 60% | ⬜ |
| Errores 5xx/día | ? | < 10 | ⬜ |
| Endpoints documentados | 0% | 100% | ⬜ |

---

# 🚨 RIESGOS Y MITIGACIÓN

| Riesgo | Probabilidad | Impacto | Mitigación |
|--------|--------------|---------|------------|
| Breaking changes en API | Media | Alto | Mantener backward compatibility |
| Regresiones de seguridad | Baja | Crítico | Tests automatizados + review |
| Timeout en dependencias | Media | Medio | Implementar circuit breaker |
| Carga en migración SQL | Baja | Medio | Ejecutar en horario bajo tráfico |

---

# 📞 CONTACTOS Y ESCALACIÓN

| Rol | Responsabilidad |
|-----|-----------------|
| Tech Lead | Decisiones de arquitectura |
| Security Lead | Aprobación de cambios de seguridad |
| DBA | Migraciones de base de datos |
| DevOps | Configuración de entornos |

---

# 📝 CHANGELOG

| Fecha | Versión | Cambios |
|-------|---------|---------|
| 2026-02-08 | 1.0 | Creación inicial del roadmap |

---

**Próxima revisión:** Fin de Sprint 1 (Semana 2)

