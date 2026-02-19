# 🔴 CRÍTICO #003: Configuración CORS Multi-Ambiente

## Problema
```java
// Solo funciona en localhost
corsConfiguration.setAllowedOrigins(java.util.List.of("http://localhost:4200"));
```

## Solución

### 1. application.properties
```properties
# CORS - Lista de orígenes permitidos separados por coma
cors.allowed-origins=http://localhost:4200,http://localhost:3000
```

### 2. application-prod.properties
```properties
# Producción - Dominios reales
cors.allowed-origins=https://mitienda.com,https://www.mitienda.com,https://admin.mitienda.com
```

### 3. SecurityConfig.java Refactorizado
```java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${cors.allowed-origins}")
    private String allowedOrigins;

    // ... otros campos

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            // ... resto de configuración
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        // Parsear orígenes desde properties
        List<String> origins = Arrays.asList(allowedOrigins.split(","));
        configuration.setAllowedOrigins(origins);
        
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L); // Cache preflight por 1 hora
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
```

## Estimación: 2 horas

