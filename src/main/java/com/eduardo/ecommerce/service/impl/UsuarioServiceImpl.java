package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.config.FrontendConfig;
import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.ChangePasswordRequestDto;
import com.eduardo.ecommerce.model.entity.*;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.repository.PasswordResetTokenRepository;
import com.eduardo.ecommerce.repository.RolRepository;
import com.eduardo.ecommerce.repository.UsuarioRepository;
import com.eduardo.ecommerce.model.dto.RegisterRequestDto;
import com.eduardo.ecommerce.model.dto.UsuarioResponseDto;
import com.eduardo.ecommerce.service.IClienteService;
import com.eduardo.ecommerce.service.IEmailService;
import com.eduardo.ecommerce.service.IUsuarioService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ✅ MEDIO-004 FIX: UsuarioServiceImpl con logging apropiado usando SLF4J
 */
@Slf4j
@Service
public class UsuarioServiceImpl implements IUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;
    private final IClienteService clienteService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final FrontendConfig frontendConfig; // ✅ MEDIO-011
    private final IEmailService emailService;    // ✅ MEDIO-011

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository, RolRepository rolRepository,
                              ClienteRepository clienteRepository, PasswordEncoder passwordEncoder, IClienteService clienteService,
                              PasswordResetTokenRepository passwordResetTokenRepository,
                              FrontendConfig frontendConfig, IEmailService emailService) { // ✅ Inyectar dependencias
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.clienteRepository = clienteRepository;
        this.clienteService = clienteService;
        this.passwordEncoder = passwordEncoder;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.frontendConfig = frontendConfig;
        this.emailService = emailService;
    }

    // ====================================================================
    // MÉTODOS DE CREACIÓN (Devuelven DTOs Seguros)
    // ====================================================================

    // ✅ Sobrescribe con transacción de escritura
    @Override
    @Transactional // Sin readOnly = permite escritura
    public UsuarioResponseDto registerUser(RegisterRequestDto registerDto) { // <-- CORREGIDO: Retorna DTO
        try {
            if (usuarioRepository.existsByEmail(registerDto.getEmail())) {
                throw new BadRequestException("El email ya está registrado");
            }

            Usuario usuario = Usuario.builder()
                    .email(registerDto.getEmail())
                    .password(passwordEncoder.encode(registerDto.getPassword()))
                    .enabled(true)
                    .roles(new HashSet<>())
                    .build();

            Rol rolUser = rolRepository.findByNombre("ROLE_USER")
                    .orElseThrow(() -> new BadRequestException("Rol ROLE_USER no encontrado"));
            usuario.getRoles().add(rolUser);

            Usuario usuarioGuardado = usuarioRepository.save(usuario);

            Cliente cliente = Cliente.builder()
                    .nombre(registerDto.getNombre())
                    .apellido(registerDto.getApellido())
                    .telefono(registerDto.getTelefono())
                    .usuario(usuarioGuardado)
                    .registrationChannel(OrderChannel.ONLINE)
                    .build();

            clienteService.save(cliente);

            return mapToDto(usuarioGuardado); // <-- Mapeo y retorno del DTO

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al registrar el usuario: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ✅ Sobrescribe con transacción de escritura
    @Override
    @Transactional // Sin readOnly = permite escritura
    public UsuarioResponseDto createAdminUser(String email, String password, List<String> roleNames) { // <-- CORREGIDO: Retorna DTO
        try {
            if (usuarioRepository.existsByEmail(email)) {
                throw new BadRequestException("El email ya está registrado");
            }

            Usuario usuario = Usuario.builder()
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .roles(new HashSet<>())
                    .build();

            Set<Rol> roles = new HashSet<>();
            for (String roleName : roleNames) {
                Rol rol = rolRepository.findByNombre(roleName)
                        .orElseThrow(() -> new BadRequestException("Rol " + roleName + " no encontrado"));
                roles.add(rol);
            }
            usuario.setRoles(roles);

            Usuario usuarioGuardado = usuarioRepository.save(usuario);

            return mapToDto(usuarioGuardado); // <-- Mapeo y retorno del DTO

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al crear usuario administrador: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ====================================================================
    // MÉTODOS DE RECUPERACIÓN Y CONTROL
    // ====================================================================

    @Override
    @Transactional
    public void forcePasswordChange(Integer userId, String newPassword) {
        Usuario usuario = usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", "id", userId));

        usuario.setPassword(passwordEncoder.encode(newPassword));
        usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    @Override
    public Usuario findByEmail(String email) {
        // Se mantiene la entidad para uso INTERNO (Autenticación/Spring Security)
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado con email: " + email));
    }

    // ... (restantes métodos de password y existencia se mantienen correctos)

    @Override
    @Transactional
    public void changePassword(Authentication authentication, ChangePasswordRequestDto request) {
        String userEmail = authentication.getName();
        Usuario usuario = usuarioRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        if (!passwordEncoder.matches(request.getOldPassword(), usuario.getPassword())) {
            throw new BadRequestException("La contraseña actual es incorrecta.");
        }

        usuario.setPassword(passwordEncoder.encode(request.getNewPassword()));
        usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void createPasswordResetTokenForUser(String email) {
        Optional<Usuario> userOptional = usuarioRepository.findByEmail(email);
        if (userOptional.isPresent()) {
            Usuario usuario = userOptional.get();
            PasswordResetToken myToken = new PasswordResetToken(usuario);
            passwordResetTokenRepository.save(myToken);

            // ✅ MEDIO-011 FIX: Usar configuración dinámica para URL de reset
            String resetUrl = frontendConfig.getResetPasswordUrl(myToken.getToken());

            log.info("Token de restablecimiento de contraseña generado para usuario: {} | URL: {}",
                    email, resetUrl);

            // ✅ MEDIO-011 FIX: Enviar email real usando el servicio
            emailService.sendPasswordResetEmail(usuario.getEmail(), resetUrl);
        }
    }

    @Override
    @Transactional
    public void validateAndResetPassword(String token, String newPassword) {
        PasswordResetToken passToken = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new BadRequestException("Token de restablecimiento inválido o ya utilizado."));

        if (passToken.isExpired()) {
            passwordResetTokenRepository.delete(passToken);
            throw new BadRequestException("El token ha expirado. Por favor, solicita un nuevo restablecimiento.");
        }

        Usuario usuario = passToken.getUsuario();
        usuario.setPassword(passwordEncoder.encode(newPassword));
        usuarioRepository.save(usuario);

        passwordResetTokenRepository.delete(passToken);
    }


    // ✅ Hereda readOnly = true del nivel de clase
    @Override
    public boolean existsByEmail(String email) {
        return usuarioRepository.existsByEmail(email);
    }

    // ====================================================================
    // MÉTODO PRIVADO DE MAPEO
    // ====================================================================
    private UsuarioResponseDto mapToDto(Usuario usuario) {
        Set<String> roleNames = usuario.getRoles().stream()
                .map(Rol::getNombre)
                .collect(Collectors.toSet());

        return UsuarioResponseDto.builder()
                .id(usuario.getId())
                .email(usuario.getEmail())
                .roles(roleNames)
                .build();
    }
}