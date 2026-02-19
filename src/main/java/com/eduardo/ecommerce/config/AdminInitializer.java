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

/**
 * Inicializador de usuario administrador
 *
 * Crea el usuario admin inicial usando variables de entorno seguras.
 * Se ejecuta al arranque de la aplicación cuando app.admin.create-on-startup=true
 *
 * Variables requeridas:
 * - ADMIN_EMAIL: Email del administrador
 * - ADMIN_PASSWORD: Contraseña del administrador (será encriptada con BCrypt)
 * - APP_ADMIN_CREATE_ON_STARTUP: true para habilitar creación automática
 *
 * @author Sistema de Seguridad
 * @since CRÍTICO-002 fix
 */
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
        // Verificar si la creación está habilitada
        if (!createOnStartup) {
            log.debug("Creación automática de admin deshabilitada (app.admin.create-on-startup=false)");
            return;
        }

        // Validar que las credenciales estén configuradas
        if (adminEmail == null || adminEmail.trim().isEmpty()) {
            log.warn("❌ Variable ADMIN_EMAIL no configurada - No se creará usuario admin");
            return;
        }

        if (adminPassword == null || adminPassword.trim().isEmpty()) {
            log.warn("❌ Variable ADMIN_PASSWORD no configurada - No se creará usuario admin");
            return;
        }

        // Validar formato de email básico
        if (!adminEmail.contains("@") || !adminEmail.contains(".")) {
            log.error("❌ ADMIN_EMAIL tiene formato inválido: {}", adminEmail);
            return;
        }

        // Verificar si ya existe un usuario con ese email
        if (usuarioRepository.findByEmail(adminEmail).isPresent()) {
            log.info("✅ Usuario admin ya existe: {}", adminEmail);
            return;
        }

        try {
            createAdminUser();
        } catch (Exception e) {
            log.error("❌ Error al crear usuario admin: {}", e.getMessage(), e);
            throw new RuntimeException("Fallo al crear usuario administrador inicial", e);
        } finally {
            // Limpiar contraseña de memoria por seguridad
            adminPassword = null;
        }
    }

    private void createAdminUser() {
        // Buscar el rol SUPER_ADMIN
        Rol rolSuperAdmin = rolRepository.findByNombre("ROLE_SUPER_ADMIN")
            .orElseThrow(() -> new RuntimeException("Rol ROLE_SUPER_ADMIN no encontrado. Verificar que las migraciones se ejecutaron correctamente."));

        // Validar fortaleza mínima de contraseña
        if (adminPassword.length() < 8) {
            throw new RuntimeException("ADMIN_PASSWORD debe tener al menos 8 caracteres");
        }

        // Crear usuario administrador
        Usuario admin = Usuario.builder()
            .email(adminEmail)
            .password(passwordEncoder.encode(adminPassword))
            .enabled(true)
            .build();

        // Asignar rol de super admin
        admin.getRoles().add(rolSuperAdmin);

        // Guardar en base de datos
        Usuario savedAdmin = usuarioRepository.save(admin);

        log.info("✅ Usuario administrador creado exitosamente:");
        log.info("   📧 Email: {}", savedAdmin.getEmail());
        log.info("   🆔 ID: {}", savedAdmin.getId());
        log.info("   🔑 Roles: {}", savedAdmin.getRoles().size());
        log.info("   ✅ Estado: {}", savedAdmin.getEnabled() ? "Habilitado" : "Deshabilitado");

        log.warn("🔐 IMPORTANTE: La contraseña del admin ha sido encriptada y eliminada de memoria");
        log.warn("📝 RECORDATORIO: Cambiar ADMIN_PASSWORD en variables de entorno después del primer inicio");
    }
}
