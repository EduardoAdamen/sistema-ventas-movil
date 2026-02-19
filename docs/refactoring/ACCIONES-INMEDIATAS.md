# 🚀 ACCIONES INMEDIATAS - SPRINT 1

## ⚠️ ANTES DE HACER CUALQUIER COMMIT

### 1. Crear archivo .gitignore actualizado
```gitignore
# IDE
.idea/
*.iml
.vscode/

# Build
target/
*.class

# Logs
*.log
hs_err_pid*
replay_pid*

# Secrets - CRÍTICO
.env
.env.local
application-local.properties
application-secrets.properties

# Uploads
uploads/

# OS
.DS_Store
Thumbs.db
```

### 2. Verificar que secrets NO están en git history
```bash
# Buscar passwords en historial
git log -p | grep -i "password"
git log -p | grep -i "secret"

# Si encuentra algo, considerar reescribir historial o rotar credenciales
```

---

## 📋 CHECKLIST PRE-PRODUCCIÓN

### Seguridad (BLOQUEANTES)
- [ ] Secrets externalizados a variables de entorno
- [ ] JWT secret rotado (el actual está comprometido)
- [ ] CORS configurado para dominios de producción
- [ ] Rate limiting implementado en /login y /forgot-password
- [ ] Validación de archivos subidos con magic bytes

### Validaciones Financieras (BLOQUEANTES)
- [ ] Monto máximo de pedido: $50,000
- [ ] Descuento máximo: 50%
- [ ] Precio manual POS: entre 50% y 100% del original

### Performance (RECOMENDADO)
- [ ] Índice en pedidos.fecha_creacion
- [ ] @Transactional(readOnly = true) en queries de lectura
- [ ] EntityGraph para evitar N+1

### Observabilidad (RECOMENDADO)
- [ ] Spring Boot Actuator habilitado
- [ ] Logging estructurado en pagos
- [ ] Health check funcional

---

## 🔧 COMANDOS ÚTILES

### Compilar y verificar
```bash
./mvnw clean compile
./mvnw test
```

### Ejecutar con perfil de desarrollo
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Ejecutar con variables de entorno
```bash
DB_USERNAME=root DB_PASSWORD=xxx JWT_SECRET=xxx ./mvnw spring-boot:run
```

---

## 📞 SOPORTE

En caso de encontrar vulnerabilidades adicionales:
1. NO commitear información sensible
2. Documentar en este directorio
3. Priorizar según severidad

---

**Generado:** 2026-02-08  
**Por:** Análisis Automatizado de Arquitectura

