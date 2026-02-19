# 🟡 ALTO #011: Validación Flexible de Teléfono

## Problema
```java
// RegisterRequestDto.java
@Pattern(regexp = "^[0-9]{10,20}$", message = "...", groups = {})
private String telefono;
// ❌ @Pattern sin @NotBlank permite string vacío ""
// ❌ groups = {} no tiene sentido
// ❌ No acepta formatos internacionales con + o espacios
```

## Impacto
- Validación inconsistente
- Rechaza formatos válidos como "+52 81 1234 5678"
- Acepta strings vacíos que luego fallan en otros lugares

---

## Solución Completa

### 1. Crear Validador Custom de Teléfono

```java
// PhoneNumber.java - Anotación custom
package com.eduardo.ecommerce.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = PhoneNumberValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface PhoneNumber {
    
    String message() default "Número de teléfono inválido";
    
    Class<?>[] groups() default {};
    
    Class<? extends Payload>[] payload() default {};
    
    /**
     * Si es true, permite campo vacío/null
     */
    boolean optional() default true;
}
```

### 2. Implementar Validador

```java
// PhoneNumberValidator.java
package com.eduardo.ecommerce.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern;

public class PhoneNumberValidator implements ConstraintValidator<PhoneNumber, String> {

    // Patrones aceptados:
    // - Nacional: 8112345678 (10 dígitos)
    // - Con código país: +528112345678, +52 81 1234 5678
    // - Formateado: 81-1234-5678, (81) 1234-5678
    
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^(\\+\\d{1,3}[\\s.-]?)?" +    // Código de país opcional: +52, +1, +52-
        "(\\(?\\d{2,4}\\)?[\\s.-]?)?" + // Código de área opcional: (81), 81-
        "\\d{4,8}[\\s.-]?" +            // Primera parte: 1234
        "\\d{4,8}$"                     // Segunda parte: 5678
    );

    // Versión más simple si solo aceptas México
    private static final Pattern PHONE_PATTERN_MX = Pattern.compile(
        "^(\\+?52)?[\\s.-]?" +    // +52 opcional
        "\\d{10}$"                // 10 dígitos
    );

    private boolean optional;

    @Override
    public void initialize(PhoneNumber annotation) {
        this.optional = annotation.optional();
    }

    @Override
    public boolean isValid(String phone, ConstraintValidatorContext context) {
        // Si es opcional y está vacío, es válido
        if (phone == null || phone.isBlank()) {
            return optional;
        }

        // Limpiar espacios y caracteres especiales para validar
        String cleanPhone = phone.replaceAll("[\\s.()-]", "");

        // Validar longitud mínima y máxima
        if (cleanPhone.length() < 10 || cleanPhone.length() > 15) {
            return false;
        }

        // Si empieza con +, validar código de país
        if (cleanPhone.startsWith("+")) {
            return cleanPhone.substring(1).matches("\\d{10,14}");
        }

        // Solo dígitos
        return cleanPhone.matches("\\d{10,15}");
    }
}
```

### 3. Actualizar DTO

```java
// RegisterRequestDto.java
package com.eduardo.ecommerce.model.dto;

import com.eduardo.ecommerce.validation.PhoneNumber;
import jakarta.validation.constraints.*;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequestDto {

    @NotBlank(message = "El nombre es requerido")
    @Size(min = 2, max = 100, message = "El nombre debe tener entre 2 y 100 caracteres")
    private String nombre;

    @NotBlank(message = "El apellido es requerido")
    @Size(min = 2, max = 100, message = "El apellido debe tener entre 2 y 100 caracteres")
    private String apellido;

    @NotBlank(message = "El email es requerido")
    @Email(message = "El email debe tener un formato válido")
    private String email;

    // ✅ NUEVA VALIDACIÓN
    @PhoneNumber(
        optional = true,
        message = "El teléfono debe tener entre 10 y 15 dígitos. Formatos válidos: 8112345678, +52 81 1234 5678"
    )
    private String telefono;

    @NotBlank(message = "La contraseña es requerida")
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
    private String password;

    @NotBlank(message = "La dirección es requerida")
    private String direccion;
}
```

### 4. Servicio de Normalización de Teléfono

```java
// PhoneNumberNormalizer.java
package com.eduardo.ecommerce.util;

import org.springframework.stereotype.Component;

@Component
public class PhoneNumberNormalizer {

    private static final String DEFAULT_COUNTRY_CODE = "+52"; // México

    /**
     * Normaliza un número de teléfono a formato estándar
     * Ejemplo: "81 1234 5678" -> "+528112345678"
     */
    public String normalize(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }

        // Remover todos los caracteres no numéricos excepto +
        String cleaned = phone.replaceAll("[^0-9+]", "");

        // Si ya tiene código de país
        if (cleaned.startsWith("+")) {
            return cleaned;
        }

        // Si tiene 10 dígitos (México sin código de país)
        if (cleaned.length() == 10) {
            return DEFAULT_COUNTRY_CODE + cleaned;
        }

        // Si tiene 12 dígitos y empieza con 52 (México)
        if (cleaned.length() == 12 && cleaned.startsWith("52")) {
            return "+" + cleaned;
        }

        // Retornar como está si no encaja en ningún patrón
        return cleaned;
    }

    /**
     * Formatea para mostrar al usuario
     * Ejemplo: "+528112345678" -> "+52 81 1234 5678"
     */
    public String format(String phone) {
        if (phone == null || phone.isBlank()) {
            return "";
        }

        String cleaned = phone.replaceAll("[^0-9+]", "");

        // Formato para México
        if (cleaned.startsWith("+52") && cleaned.length() == 13) {
            return String.format("%s %s %s %s",
                cleaned.substring(0, 3),   // +52
                cleaned.substring(3, 5),   // 81
                cleaned.substring(5, 9),   // 1234
                cleaned.substring(9, 13)   // 5678
            );
        }

        return phone;
    }

    /**
     * Verifica si dos teléfonos son iguales (ignorando formato)
     */
    public boolean areEqual(String phone1, String phone2) {
        String normalized1 = normalize(phone1);
        String normalized2 = normalize(phone2);

        if (normalized1 == null && normalized2 == null) {
            return true;
        }
        if (normalized1 == null || normalized2 == null) {
            return false;
        }

        return normalized1.equals(normalized2);
    }
}
```

### 5. Usar Normalización en Servicio

```java
// ClienteServiceImpl.java
@Service
@RequiredArgsConstructor
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clienteRepository;
    private final PhoneNumberNormalizer phoneNormalizer;

    @Override
    @Transactional
    public ClienteDto create(RegisterRequestDto dto) {
        Cliente cliente = new Cliente();
        cliente.setNombre(dto.getNombre());
        cliente.setApellido(dto.getApellido());
        cliente.setEmail(dto.getEmail());
        
        // ✅ Normalizar teléfono antes de guardar
        cliente.setTelefono(phoneNormalizer.normalize(dto.getTelefono()));
        
        cliente.setDireccion(dto.getDireccion());
        
        return mapToDto(clienteRepository.save(cliente));
    }

    @Override
    public ClienteDto mapToDto(Cliente cliente) {
        ClienteDto dto = new ClienteDto();
        // ...otros campos...
        
        // ✅ Formatear teléfono para mostrar
        dto.setTelefono(phoneNormalizer.format(cliente.getTelefono()));
        
        return dto;
    }
}
```

---

## Formatos Aceptados

| Entrada | Válido | Normalizado |
|---------|--------|-------------|
| `8112345678` | ✅ | `+528112345678` |
| `81 1234 5678` | ✅ | `+528112345678` |
| `81-1234-5678` | ✅ | `+528112345678` |
| `(81) 1234 5678` | ✅ | `+528112345678` |
| `+52 81 1234 5678` | ✅ | `+528112345678` |
| `+528112345678` | ✅ | `+528112345678` |
| `+1 555 123 4567` | ✅ | `+15551234567` |
| `12345` | ❌ | - (muy corto) |
| `abc123` | ❌ | - (letras) |
| `""` (vacío) | ✅ | `null` (opcional) |
| `null` | ✅ | `null` (opcional) |

---

## Test de Validación

```java
@SpringBootTest
class PhoneValidationTest {

    @Autowired
    private Validator validator;

    @Autowired
    private PhoneNumberNormalizer normalizer;

    @ParameterizedTest
    @ValueSource(strings = {
        "8112345678",
        "81 1234 5678",
        "81-1234-5678",
        "+52 81 1234 5678",
        "+528112345678",
        "+1 555 123 4567"
    })
    void shouldAcceptValidPhoneNumbers(String phone) {
        RegisterRequestDto dto = validDto();
        dto.setTelefono(phone);

        Set<ConstraintViolation<RegisterRequestDto>> violations = 
            validator.validate(dto);

        assertThat(violations).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "12345",          // muy corto
        "123",            // muy corto
        "abcdefghij",     // letras
        "81-ABCD-5678"    // letras mezcladas
    })
    void shouldRejectInvalidPhoneNumbers(String phone) {
        RegisterRequestDto dto = validDto();
        dto.setTelefono(phone);

        Set<ConstraintViolation<RegisterRequestDto>> violations = 
            validator.validate(dto);

        assertThat(violations).isNotEmpty();
    }

    @Test
    void shouldAcceptEmptyPhoneWhenOptional() {
        RegisterRequestDto dto = validDto();
        dto.setTelefono(""); // Vacío

        Set<ConstraintViolation<RegisterRequestDto>> violations = 
            validator.validate(dto);

        assertThat(violations).isEmpty();
    }

    @Test
    void shouldAcceptNullPhoneWhenOptional() {
        RegisterRequestDto dto = validDto();
        dto.setTelefono(null);

        Set<ConstraintViolation<RegisterRequestDto>> violations = 
            validator.validate(dto);

        assertThat(violations).isEmpty();
    }

    @Test
    void normalizer_ShouldNormalizePhoneNumber() {
        assertEquals("+528112345678", normalizer.normalize("81 1234 5678"));
        assertEquals("+528112345678", normalizer.normalize("8112345678"));
        assertEquals("+528112345678", normalizer.normalize("+52 81 1234 5678"));
        assertEquals("+15551234567", normalizer.normalize("+1 555 123 4567"));
    }

    @Test
    void normalizer_ShouldFormatPhoneNumber() {
        assertEquals("+52 81 1234 5678", normalizer.format("+528112345678"));
    }

    private RegisterRequestDto validDto() {
        return RegisterRequestDto.builder()
            .nombre("Test")
            .apellido("User")
            .email("test@test.com")
            .password("Password123!")
            .direccion("Calle 123")
            .build();
    }
}
```

---

## Pasos de Implementación

1. [ ] Crear anotación `@PhoneNumber`
2. [ ] Crear `PhoneNumberValidator`
3. [ ] Crear `PhoneNumberNormalizer`
4. [ ] Actualizar `RegisterRequestDto` con nueva validación
5. [ ] Modificar `ClienteServiceImpl` para normalizar teléfonos
6. [ ] Tests parametrizados
7. [ ] Actualizar documentación de API

---

## Estimación: 1 hora

**Desglose:**
- Crear validador custom: 20 min
- Crear normalizador: 15 min
- Actualizar DTO y Service: 10 min
- Tests: 15 min

