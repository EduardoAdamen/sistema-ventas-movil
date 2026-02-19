# 🟢 MEDIO #011: URL de Reset Password Hardcodeada

## Problema
```java
// UsuarioServiceImpl.java:173
String resetUrl = "http://localhost:3000/reset-password?token=" + myToken.getToken();
// ❌ URL hardcoded - no funcionará en producción
```

## Impacto
- Emails de reset apuntan a localhost en producción
- Usuarios no pueden recuperar contraseña
- Requiere cambio de código para cada entorno

---

## Solución

### 1. Agregar Configuración

```properties
# application.properties

# URL base del frontend (para emails)
app.frontend.base-url=${FRONTEND_URL:http://localhost:3000}

# Rutas específicas
app.frontend.reset-password-path=/reset-password
app.frontend.verify-email-path=/verify-email
```

### 2. Crear Clase de Configuración

```java
// FrontendConfig.java
package com.eduardo.ecommerce.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "app.frontend")
public class FrontendConfig {

    private String baseUrl = "http://localhost:3000";
    private String resetPasswordPath = "/reset-password";
    private String verifyEmailPath = "/verify-email";
    private String orderConfirmationPath = "/orders";

    public String getResetPasswordUrl(String token) {
        return baseUrl + resetPasswordPath + "?token=" + token;
    }

    public String getVerifyEmailUrl(String token) {
        return baseUrl + verifyEmailPath + "?token=" + token;
    }

    public String getOrderUrl(Integer orderId) {
        return baseUrl + orderConfirmationPath + "/" + orderId;
    }
}
```

### 3. Modificar UsuarioServiceImpl

```java
// UsuarioServiceImpl.java
@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final FrontendConfig frontendConfig;
    private final EmailService emailService;
    // ...otros campos

    @Override
    @Transactional
    public void sendPasswordResetEmail(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        String token = generateResetToken();
        saveResetToken(usuario, token);

        // ✅ Usar configuración en vez de hardcode
        String resetUrl = frontendConfig.getResetPasswordUrl(token);

        emailService.sendPasswordResetEmail(usuario.getEmail(), resetUrl);
    }
}
```

### 4. Configuración por Entorno

```properties
# application-dev.properties
app.frontend.base-url=http://localhost:3000

# application-staging.properties
app.frontend.base-url=https://staging.mitienda.com

# application-prod.properties
app.frontend.base-url=https://mitienda.com
```

---

## Pasos de Implementación

1. [ ] Agregar propiedades en application.properties
2. [ ] Crear FrontendConfig.java
3. [ ] Modificar UsuarioServiceImpl
4. [ ] Crear archivos de configuración por entorno
5. [ ] Verificar que emails tienen URL correcta
6. [ ] Test

---

## Estimación: 0.5 horas

