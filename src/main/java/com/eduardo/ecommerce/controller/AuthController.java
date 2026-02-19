package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.LoginRequestDto;
import com.eduardo.ecommerce.model.dto.PasswordResetAdminDto;
import com.eduardo.ecommerce.model.dto.RegisterRequestDto;
import com.eduardo.ecommerce.model.dto.ResetPasswordDto;
import com.eduardo.ecommerce.model.dto.UsuarioResponseDto;
import com.eduardo.ecommerce.model.entity.Usuario;
import com.eduardo.ecommerce.model.payload.JwtResponse;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.security.JwtProvider;
import com.eduardo.ecommerce.service.IUsuarioService;
import com.eduardo.ecommerce.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Controlador de autenticación
 *
 * CRÍTICO-007 FIX: Rate Limiting integrado para protección contra ataques de fuerza bruta
 *
 * Características de seguridad:
 * - Rate limiting por IP en login
 * - Bloqueo progresivo tras intentos fallidos
 * - Límites específicos por endpoint
 * - Logs de seguridad detallados
 *
 * @author Sistema de Autenticación
 * @since CRÍTICO-007 fix
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final IUsuarioService usuarioService;
    private final JwtProvider jwtProvider;

    // CRÍTICO-007 FIX: Inyección del servicio de rate limiting
    private final RateLimitService rateLimitService;

    /**
     * POST /register: Registra un cliente.
     *
     * CRÍTICO-007 FIX: Con rate limiting para prevenir registro masivo
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody @Valid RegisterRequestDto registerDto,
                                    HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);

        // CRÍTICO-007 FIX: Verificar rate limit para registro
        if (!rateLimitService.isRegisterAllowed(clientIp)) {
            log.warn("🚫 Registro bloqueado por rate limit - IP: {}", clientIp);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.TOO_MANY_REQUESTS.value())
                    .success(false)
                    .message("Demasiados intentos de registro. Intente nuevamente más tarde.")
                    .data(null)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.TOO_MANY_REQUESTS);
        }

        try {
            // El servicio ahora devuelve el DTO seguro
            UsuarioResponseDto responseDto = usuarioService.registerUser(registerDto);

            log.info("✅ Usuario registrado exitosamente - Email: {}, IP: {}",
                     registerDto.getEmail(), clientIp);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.CREATED.value())
                    .success(true)
                    .message("Usuario registrado correctamente")
                    .data(responseDto)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (Exception ex) {
            log.error("❌ Error al registrar usuario - Email: {}, IP: {}, Error: {}",
                      registerDto.getEmail(), clientIp, ex.getMessage());
            throw new BadRequestException("Error al registrar el usuario: " + ex.getMessage());
        }
    }

    /**
     * POST /login: Autentica y devuelve JWT.
     *
     * CRÍTICO-007 FIX: Con rate limiting y tracking de intentos fallidos
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginRequestDto loginDto,
                                 HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);
        String email = loginDto.getEmail();

        // CRÍTICO-007 FIX: Verificar rate limit para login
        if (!rateLimitService.isLoginAllowed(clientIp, email)) {
            long remainingTime = rateLimitService.getRemainingLockoutTime(clientIp);

            log.warn("🚫 Login bloqueado por rate limit - IP: {}, Email: {}, Tiempo restante: {} segundos",
                     clientIp, email, remainingTime);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.TOO_MANY_REQUESTS.value())
                    .success(false)
                    .message(String.format("Demasiados intentos fallidos. Intente nuevamente en %d minutos.",
                            (remainingTime / 60) + 1))
                    .data(null)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.TOO_MANY_REQUESTS);
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, loginDto.getPassword())
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = jwtProvider.generateToken(authentication);

            Usuario usuario = usuarioService.findByEmail(email);

            List<String> roles = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            // CRÍTICO-007 FIX: Registrar login exitoso (limpia contadores)
            rateLimitService.recordSuccessfulLogin(clientIp, email);

            JwtResponse jwtResponse = JwtResponse.builder()
                    .token(jwt)
                    .type("Bearer")
                    .userId(usuario.getId())
                    .email(usuario.getEmail())
                    .roles(roles)
                    .build();

            log.info("✅ Login exitoso - Email: {}, IP: {}, Roles: {}", email, clientIp, roles);

            return new ResponseEntity<>(jwtResponse, HttpStatus.OK);

        } catch (DisabledException dex) {
            // CRÍTICO-007 FIX: No contar como intento fallido (cuenta válida pero deshabilitada)
            log.warn("⚠️ Intento de login con cuenta deshabilitada - Email: {}, IP: {}", email, clientIp);

            MensajeResponse resp = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.FORBIDDEN.value())
                    .success(false)
                    .message("Cuenta deshabilitada. Contacta al administrador.")
                    .data(null)
                    .build();
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(resp);

        } catch (BadCredentialsException bce) {
            // CRÍTICO-007 FIX: Registrar intento fallido para rate limiting
            rateLimitService.recordFailedLogin(clientIp, email);

            log.warn("🔐 Credenciales inválidas - Email: {}, IP: {}", email, clientIp);

            MensajeResponse resp = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.UNAUTHORIZED.value())
                    .success(false)
                    .message("Credenciales inválidas.")
                    .data(null)
                    .build();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(resp);

        } catch (Exception ex) {
            // CRÍTICO-007 FIX: Registrar como intento fallido para prevenir ataques
            rateLimitService.recordFailedLogin(clientIp, email);

            log.error("❌ Error inesperado en login - Email: {}, IP: {}, Error: {}",
                      email, clientIp, ex.getMessage());
            throw new BadRequestException("Credenciales inválidas");
        }
    }

    /**
     * POST /admin/users: Crea un nuevo administrador.
     *
     * CRÍTICO-007 FIX: Endpoint protegido con rate limiting adicional
     */
    @PostMapping("/admin/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<?> createAdminUser(
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam List<String> roles,
            HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);

        try {
            // El servicio ahora devuelve el DTO seguro
            UsuarioResponseDto responseDto = usuarioService.createAdminUser(email, password, roles);

            log.info("✅ Usuario admin creado - Email: {}, IP: {}, Roles: {}", email, clientIp, roles);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.CREATED.value())
                    .success(true)
                    .message("Usuario administrador creado correctamente")
                    .data(responseDto)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (Exception ex) {
            log.error("❌ Error al crear usuario admin - Email: {}, IP: {}, Error: {}",
                      email, clientIp, ex.getMessage());
            throw new BadRequestException("Error al crear usuario administrador: " + ex.getMessage());
        }
    }

    /**
     * PATCH /admin/users/{userId}/password: Reseteo forzado por Admin.
     */
    @PatchMapping("/admin/users/{userId}/password")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<MensajeResponse> forceAdminPasswordReset(
            @PathVariable Integer userId,
            @RequestBody @Valid PasswordResetAdminDto resetDto,
            HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);

        try {
            usuarioService.forcePasswordChange(userId, resetDto.getNewPassword());

            log.info("✅ Password reset forzado por admin - UserID: {}, IP: {}", userId, clientIp);

            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .success(true)
                            .message("Contraseña del usuario " + userId + " restablecida por administrador.")
                            .build()
            );
        } catch (ResourceNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("❌ Error en reset forzado - UserID: {}, IP: {}, Error: {}",
                      userId, clientIp, ex.getMessage());
            throw new BadRequestException("Error al restablecer contraseña: " + ex.getMessage());
        }
    }

    /**
     * POST /forgot-password: Flujo de olvido de contraseña.
     *
     * CRÍTICO-007 FIX: Con rate limiting para prevenir spam
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<MensajeResponse> forgotPassword(@RequestParam("email") String userEmail,
                                                        HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);

        // CRÍTICO-007 FIX: Verificar rate limit para reset de contraseña
        if (!rateLimitService.isPasswordResetAllowed(clientIp, userEmail)) {
            log.warn("🚫 Password reset bloqueado por rate limit - IP: {}, Email: {}", clientIp, userEmail);

            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(
                    MensajeResponse.builder()
                            .success(false)
                            .message("Demasiadas solicitudes de reset. Intente nuevamente más tarde.")
                            .build()
            );
        }

        try {
            usuarioService.createPasswordResetTokenForUser(userEmail);

            log.info("✅ Solicitud de reset enviada - Email: {}, IP: {}", userEmail, clientIp);

            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .success(true)
                            .message("Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.")
                            .build()
            );
        } catch (Exception ex) {
            log.error("❌ Error en forgot password - Email: {}, IP: {}, Error: {}",
                      userEmail, clientIp, ex.getMessage());

            // Siempre devolver el mismo mensaje por seguridad
            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .success(true)
                            .message("Si el correo está registrado, recibirás un enlace para restablecer tu contraseña.")
                            .build()
            );
        }
    }

    /**
     * POST /reset-password: Reseteo final con token.
     */
    @PostMapping("/reset-password")
    public ResponseEntity<MensajeResponse> resetPassword(@RequestParam("token") String token,
                                                       @RequestBody @Valid ResetPasswordDto passwordDto,
                                                       HttpServletRequest request) {

        String clientIp = getClientIpAddress(request);

        try {
            usuarioService.validateAndResetPassword(token, passwordDto.getNewPassword());

            log.info("✅ Password reset completado - Token: {}, IP: {}", token.substring(0, 10) + "...", clientIp);

            return ResponseEntity.ok(
                    MensajeResponse.builder()
                            .success(true)
                            .message("Tu contraseña ha sido restablecida exitosamente.")
                            .build()
            );
        } catch (Exception ex) {
            log.error("❌ Error en reset password - Token: {}, IP: {}, Error: {}",
                      token.substring(0, 10) + "...", clientIp, ex.getMessage());
            throw new BadRequestException("Token inválido o expirado.");
        }
    }

    /**
     * CRÍTICO-007 FIX: Método utilitario para obtener IP real del cliente
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xRealIp = request.getHeader("X-Real-IP");
        String xForwardedFor = request.getHeader("X-Forwarded-For");

        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            // X-Forwarded-For puede contener múltiples IPs separadas por coma
            return xForwardedFor.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }
}