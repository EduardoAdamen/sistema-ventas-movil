# 🔴 CRÍTICO #002: Email Admin Hardcodeado en Migración SQL

## Problema
```sql
-- V2__insert_super_admin.sql
-- ❌ Email personal expuesto en código fuente
INSERT INTO usuarios (email, password, enabled)
SELECT 'cesaradame624@gmail.com', '$2a$10$wPCwi1.Ku5lk8g5JGG2ZjO9fRM2oC8CpsnH1IQuqOSfFbX9w8.YL.', TRUE
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE email = 'cesaradame624@gmail.com');
```

## Impacto
- 🚨 Email personal expuesto públicamente si el repo es público
- 🚨 Hash de contraseña visible (aunque es BCrypt, facilita ataques offline)
- 🚨 Violación de privacidad/GDPR
- 🚨 Si alguien obtiene el hash, puede intentar crackearlo

---

## Solución Completa

### Opción 1: Usar Variables de Entorno en Migración (Recomendado)

#### 1.1 Modificar la migración SQL para usar placeholders

```sql
-- V2__insert_super_admin.sql (MODIFICADO)
-- Admin inicial - credenciales desde variables de entorno
-- Este script usa placeholders que Flyway reemplaza

INSERT INTO usuarios (email, password, enabled)
SELECT '${ADMIN_EMAIL}', '${ADMIN_PASSWORD_HASH}', TRUE
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE email = '${ADMIN_EMAIL}');

INSERT INTO roles (nombre) 
VALUES ('ROLE_SUPER_ADMIN')
ON CONFLICT (nombre) DO NOTHING;

-- Asignar rol al admin
INSERT INTO usuario_roles (usuario_id, rol_id)
SELECT u.id, r.id 
FROM usuarios u, roles r 
WHERE u.email = '${ADMIN_EMAIL}' AND r.nombre = 'ROLE_SUPER_ADMIN'
AND NOT EXISTS (
    SELECT 1 FROM usuario_roles ur 
    WHERE ur.usuario_id = u.id AND ur.rol_id = r.id
);
```

#### 1.2 Configurar Flyway para usar placeholders

```properties
# application.properties
spring.flyway.placeholders.ADMIN_EMAIL=${ADMIN_EMAIL:admin@empresa.com}
spring.flyway.placeholders.ADMIN_PASSWORD_HASH=${ADMIN_PASSWORD_HASH}
```

#### 1.3 Agregar variables de entorno

```bash
# .env o variables de sistema
ADMIN_EMAIL=admin@miempresa.com
ADMIN_PASSWORD_HASH=$2a$10$NUEVO_HASH_GENERADO_PARA_PRODUCCION
```

---

### Opción 2: Script de Inicialización Separado (Alternativa)

#### 2.1 Crear migración limpia (solo estructura)

```sql
-- V2__create_admin_role.sql
-- Solo crea el rol, NO inserta usuario

INSERT INTO roles (nombre) 
VALUES ('ROLE_SUPER_ADMIN')
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO roles (nombre) 
VALUES ('ROLE_ADMIN')
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO roles (nombre) 
VALUES ('ROLE_USER')
ON CONFLICT (nombre) DO NOTHING;
```

#### 2.2 Crear ApplicationRunner para admin inicial

```java
// AdminInitializer.java
package com.eduardo.ecommerce.config;

import com.eduardo.ecommerce.model.entity.Rol;
import com.eduardo.ecommerce.model.entity.Usuario;
import com.eduardo.ecommerce.repository.RolRepository;
import com.eduardo.ecommerce.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:#{null}}")
    private String adminEmail;

    @Value("${app.admin.password:#{null}}")
    private String adminPassword;

    @Value("${app.admin.create-on-startup:false}")
    private boolean createOnStartup;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!createOnStartup) {
            log.debug("Creación de admin deshabilitada");
            return;
        }

        if (adminEmail == null || adminPassword == null) {
            log.warn("Variables ADMIN_EMAIL y ADMIN_PASSWORD no configuradas");
            return;
        }

        // Verificar si ya existe
        if (usuarioRepository.findByEmail(adminEmail).isPresent()) {
            log.info("Usuario admin ya existe: {}", adminEmail);
            return;
        }

        // Crear usuario admin
        Rol rolSuperAdmin = rolRepository.findByNombre("ROLE_SUPER_ADMIN")
            .orElseThrow(() -> new RuntimeException("Rol ROLE_SUPER_ADMIN no encontrado"));

        Usuario admin = new Usuario();
        admin.setEmail(adminEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setEnabled(true);
        admin.getRoles().add(rolSuperAdmin);

        usuarioRepository.save(admin);
        log.info("✅ Usuario admin creado exitosamente: {}", adminEmail);

        // Limpiar password de memoria
        adminPassword = null;
    }
}
```

#### 2.3 Configuración

```properties
# application.properties (desarrollo)
app.admin.create-on-startup=true
app.admin.email=${ADMIN_EMAIL:admin@localhost.com}
app.admin.password=${ADMIN_PASSWORD:ChangeMe123!}

# application-prod.properties (producción)
app.admin.create-on-startup=false
# En producción, crear admin manualmente o via script seguro
```

---

### Opción 3: Mover a Migración Repetible (R__)

```sql
-- R__create_super_admin.sql
-- Migración REPETIBLE - se ejecuta cada vez que cambia

DO $$
DECLARE
    v_email VARCHAR := COALESCE(current_setting('app.admin_email', true), 'admin@empresa.com');
    v_password_hash VARCHAR := COALESCE(current_setting('app.admin_password_hash', true), '$2a$10$defaulthash');
BEGIN
    IF NOT EXISTS (SELECT 1 FROM usuarios WHERE email = v_email) THEN
        INSERT INTO usuarios (email, password, enabled) 
        VALUES (v_email, v_password_hash, TRUE);
        
        RAISE NOTICE 'Admin creado: %', v_email;
    END IF;
END $$;
```

---

## Acción Inmediata: Rotar Credenciales

⚠️ **IMPORTANTE**: Si el repositorio es público o ha sido compartido:

1. **Cambiar la contraseña del admin inmediatamente** en producción
2. **Generar nuevo hash BCrypt**:

```java
// Generar nuevo hash
BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
String newHash = encoder.encode("NuevaContraseñaSegura123!");
System.out.println(newHash);
```

3. **Actualizar en base de datos**:
```sql
UPDATE usuarios 
SET password = '$2a$10$NUEVO_HASH_AQUI' 
WHERE email = 'cesaradame624@gmail.com';
```

4. **Considerar cambiar el email** a uno corporativo no personal

---

## Generar Hash BCrypt Seguro

```bash
# Con htpasswd (Apache)
htpasswd -bnBC 10 "" "MiContraseñaSegura123!" | tr -d ':\n'

# Con Python
python -c "import bcrypt; print(bcrypt.hashpw(b'MiContraseñaSegura123!', bcrypt.gensalt(10)).decode())"

# Online (solo para desarrollo)
# https://bcrypt-generator.com/
```

---

## Pasos de Implementación

1. [ ] **INMEDIATO**: Rotar contraseña del admin en producción
2. [ ] Elegir opción de solución (1, 2 o 3)
3. [ ] Implementar la solución elegida
4. [ ] Crear nueva migración V3 (no modificar V2 ya ejecutada)
5. [ ] Agregar variables de entorno al servidor
6. [ ] Documentar proceso de creación de admin en README
7. [ ] Verificar que .gitignore excluye archivos con credenciales

---

## Verificación de Seguridad

```bash
# Buscar emails hardcoded en el proyecto
grep -rn "@gmail.com" src/
grep -rn "@hotmail.com" src/
grep -rn "password" src/main/resources/db/

# Buscar en historial de git
git log -p --all -S 'cesaradame624' -- '*.sql'
```

Si encuentra resultados en el historial de git y el repo es público, considere:
- Usar `git filter-branch` o `BFG Repo-Cleaner` para limpiar historial
- O asumir que las credenciales están comprometidas y rotarlas

---

## Estimación: 1 hora

**Desglose:**
- Rotar credenciales: 15 min
- Implementar solución: 30 min
- Pruebas: 10 min
- Documentación: 5 min

