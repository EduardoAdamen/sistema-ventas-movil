# 🟡 ALTO #007: Validación de Contraseña Fuerte

## Problema
```java
@Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
private String password;
// Permite: "123456", "aaaaaa" - contraseñas muy débiles
```

## Solución

### 1. Crear anotación personalizada
```java
package com.eduardo.ecommerce.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = StrongPasswordValidator.class)
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {
    String message() default "La contraseña debe tener al menos 8 caracteres, " +
                             "una mayúscula, una minúscula, un número y un carácter especial";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
```

### 2. Crear validador
```java
package com.eduardo.ecommerce.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

public class StrongPasswordValidator implements ConstraintValidator<StrongPassword, String> {

    // Al menos 8 caracteres
    // Al menos una mayúscula
    // Al menos una minúscula
    // Al menos un número
    // Al menos un carácter especial
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
        "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$"
    );

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return false;
        }
        return PASSWORD_PATTERN.matcher(password).matches();
    }
}
```

### 3. Aplicar en DTOs
```java
// RegisterRequestDto.java
@NotBlank(message = "La contraseña es requerida")
@StrongPassword
private String password;

// ResetPasswordDto.java
@NotBlank(message = "La nueva contraseña es requerida")
@StrongPassword
private String newPassword;

// ChangePasswordRequestDto.java
@NotBlank(message = "La nueva contraseña es requerida")
@StrongPassword
private String newPassword;
```

### 4. Mensaje amigable en español
```java
// O usar messages.properties
StrongPassword.message=La contraseña debe tener: mínimo 8 caracteres, una mayúscula (A-Z), una minúscula (a-z), un número (0-9) y un carácter especial (@$!%*?&)
```

## Breaking Change
⚠️ **IMPORTANTE**: Usuarios existentes NO se verán afectados (ya tienen contraseña).
Solo afecta a:
- Nuevos registros
- Cambios de contraseña
- Resets de contraseña

## Estimación: 2 horas

