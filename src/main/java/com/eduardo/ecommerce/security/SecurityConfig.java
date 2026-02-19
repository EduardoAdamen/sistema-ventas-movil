package com.eduardo.ecommerce.security;

import com.eduardo.ecommerce.filter.RateLimitFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Configuración de seguridad principal
 *
 * CRÍTICO-003 FIX: CORS centralizado sin duplicaciones
 * CRÍTICO-007 FIX: Rate Limiting integrado en la cadena de filtros
 *
 * Cambios de seguridad aplicados:
 * - CORS gestionado centralmente via CorsConfig
 * - Rate Limiting Filter antes de autenticación
 * - Sin IPs hardcodeadas
 * - Configuración JWT stateless
 * - Autenticación por roles granular
 *
 * @author Sistema de Seguridad
 * @since CRÍTICO-003 y CRÍTICO-007 fix
 */
@Slf4j
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final CorsConfigurationSource corsConfigurationSource;

    // CRÍTICO-007 FIX: Inyección del filtro de rate limiting
    private final RateLimitFilter rateLimitFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12); // Incrementar rounds para mayor seguridad
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        authProvider.setHideUserNotFoundExceptions(false); // Mejorar logs de debug
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    /**
     * Configuración principal del filtro de seguridad
     *
     * CRÍTICO-007 FIX: Rate Limiting integrado en la cadena
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        log.info("🔒 Configurando SecurityFilterChain con Rate Limiting...");

        http
            // ====================================================================
            // CRÍTICO-003 FIX: CORS CENTRALIZADO (Sin duplicaciones)
            // ====================================================================
            .cors(cors -> cors.configurationSource(corsConfigurationSource))

            // ====================================================================
            // CSRF: Deshabilitado para APIs REST con JWT
            // ====================================================================
            .csrf(csrf -> csrf.disable())

            // ====================================================================
            // MANEJO DE EXCEPCIONES
            // ====================================================================
            .exceptionHandling(exceptions ->
                exceptions.authenticationEntryPoint(jwtAuthenticationEntryPoint)
            )

            // ====================================================================
            // SESIÓN: Stateless para JWT
            // ====================================================================
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // ====================================================================
            // AUTORIZACIÓN DE ENDPOINTS
            // ====================================================================
            .authorizeHttpRequests(auth -> auth
                // ----------------------------------------------------------------
                // ENDPOINTS PÚBLICOS (Sin autenticación)
                // ----------------------------------------------------------------

                // Autenticación y registro
                .requestMatchers("/api/v1/auth/**").permitAll()

                // Test de validaciones (CRÍTICO-008 FIX - Solo para testing)
                .requestMatchers("/api/v1/test/**").permitAll()

                // Archivos estáticos
                .requestMatchers("/uploads/**").permitAll()

                // ✅ MEDIO-007 FIX: Actuator endpoints configurados
                .requestMatchers("/actuator/health").permitAll()  // Público para monitoreo
                .requestMatchers("/actuator/info").permitAll()    // Información básica pública
                .requestMatchers("/actuator/**").hasRole("SUPER_ADMIN") // Otros endpoints solo para admin

                // ----------------------------------------------------------------
                // CATÁLOGO PÚBLICO (Solo lectura)
                // ----------------------------------------------------------------
                .requestMatchers(HttpMethod.GET, "/api/v1/productos/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/categorias/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/productos/*/reseñas").permitAll()

                // ----------------------------------------------------------------
                // ENDPOINTS DE USUARIO AUTENTICADO
                // ----------------------------------------------------------------
                .requestMatchers(HttpMethod.POST, "/api/v1/pedidos").hasRole("USER")
                .requestMatchers(HttpMethod.GET, "/api/v1/pedidos/**").hasRole("USER")
                .requestMatchers(HttpMethod.POST, "/api/v1/productos/*/reseñas").hasRole("USER")

                // ----------------------------------------------------------------
                // ENDPOINTS DE ADMINISTRACIÓN
                // ----------------------------------------------------------------
                .requestMatchers("/api/v1/admin/**").hasAnyRole("SUPER_ADMIN", "ORDER_MANAGER", "PRODUCT_MANAGER")

                // ----------------------------------------------------------------
                // CUALQUIER OTRO ENDPOINT: Requiere autenticación
                // ----------------------------------------------------------------
                .anyRequest().authenticated()
            )

            // ====================================================================
            // PROVEEDOR DE AUTENTICACIÓN Y FILTROS
            // ====================================================================
            .authenticationProvider(authenticationProvider())

            // CRÍTICO-007 FIX: Agregar Rate Limit Filter ANTES del JWT Filter
            .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        log.info("✅ SecurityFilterChain configurado correctamente con Rate Limiting");
        return http.build();
    }
}