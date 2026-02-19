package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.ChangePasswordRequestDto;
import com.eduardo.ecommerce.model.dto.RegisterRequestDto;
import com.eduardo.ecommerce.model.dto.UsuarioResponseDto;
import com.eduardo.ecommerce.model.entity.Usuario;
import org.springframework.security.core.Authentication; // Asegúrate de que sea este import
import java.util.List;

public interface IUsuarioService {
    // --- Funcionalidad existente ---
    UsuarioResponseDto registerUser(RegisterRequestDto registerDto);
    UsuarioResponseDto createAdminUser(String email, String password, List<String> roleNames);
    Usuario findByEmail(String email);
    boolean existsByEmail(String email);

    void forcePasswordChange(Integer userId, String newPassword);
    void changePassword(Authentication authentication, ChangePasswordRequestDto request);
    void createPasswordResetTokenForUser(String email);
    void validateAndResetPassword(String token, String newPassword);
}