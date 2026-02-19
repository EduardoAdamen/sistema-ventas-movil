# 🔴 CRÍTICO #007: Implementar Rate Limiting

## Problema
```java
// AuthController.java - Sin protección contra brute force
@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody @Valid LoginRequestDto loginDto) {
    // Un atacante puede intentar millones de passwords
}
```

## Solución Completa

### 1. Agregar dependencia Bucket4j
```xml
<!-- pom.xml -->
<dependency>
    <groupId>com.bucket4j</groupId>
    <artifactId>bucket4j-core</artifactId>
    <version>8.7.0</version>
</dependency>
```

### 2. Crear RateLimitingService
```java
package com.eduardo.ecommerce.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitingService {

    // Cache de buckets por IP/email
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    // Login: 5 intentos por minuto por IP
    public Bucket resolveLoginBucket(String key) {
        return buckets.computeIfAbsent(key, k -> createLoginBucket());
    }

    private Bucket createLoginBucket() {
        Bandwidth limit = Bandwidth.classic(5, Refill.greedy(5, Duration.ofMinutes(1)));
        return Bucket.builder().addLimit(limit).build();
    }

    // Password reset: 3 intentos por hora por email
    public Bucket resolvePasswordResetBucket(String email) {
        return buckets.computeIfAbsent("reset:" + email, k -> createPasswordResetBucket());
    }

    private Bucket createPasswordResetBucket() {
        Bandwidth limit = Bandwidth.classic(3, Refill.greedy(3, Duration.ofHours(1)));
        return Bucket.builder().addLimit(limit).build();
    }

    public boolean tryConsume(Bucket bucket) {
        return bucket.tryConsume(1);
    }
}
```

### 3. Modificar AuthController
```java
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RateLimitingService rateLimitingService;
    // ... otros campos

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginRequestDto loginDto,
                                   HttpServletRequest request) {
        String clientIp = getClientIP(request);
        Bucket bucket = rateLimitingService.resolveLoginBucket(clientIp);

        if (!rateLimitingService.tryConsume(bucket)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(MensajeResponse.builder()
                    .success(false)
                    .message("Demasiados intentos. Espere 1 minuto.")
                    .build());
        }

        // ... lógica de login existente
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<MensajeResponse> forgotPassword(
            @RequestParam("email") String userEmail) {
        Bucket bucket = rateLimitingService.resolvePasswordResetBucket(userEmail);

        if (!rateLimitingService.tryConsume(bucket)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(MensajeResponse.builder()
                    .success(false)
                    .message("Demasiados intentos. Espere 1 hora.")
                    .build());
        }

        // ... lógica existente
    }

    private String getClientIP(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
```

## Test de Validación
```java
@Test
void login_ShouldBlock_AfterTooManyAttempts() {
    for (int i = 0; i < 5; i++) {
        mockMvc.perform(post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"test@test.com\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized());
    }

    // El 6to intento debe ser bloqueado
    mockMvc.perform(post("/api/v1/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"test@test.com\",\"password\":\"wrong\"}"))
        .andExpect(status().isTooManyRequests());
}
```

## Estimación: 4 horas

