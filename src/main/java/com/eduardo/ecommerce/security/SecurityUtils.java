package com.eduardo.ecommerce.security;

import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.repository.ClienteRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * ✅ MEDIO-002 FIX: Utilidades de seguridad para evitar código duplicado
 *
 * Centraliza la lógica de obtener información del usuario autenticado
 * y su perfil de cliente asociado.
 */
@Component
public class SecurityUtils {

    private final ClienteRepository clienteRepository;

    public SecurityUtils(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    /**
     * ✅ MEDIO-002 FIX: Obtiene el ID del cliente asociado al usuario autenticado
     *
     * @param authentication Contexto de autenticación de Spring Security
     * @return ID del cliente
     * @throws ResourceNotFoundException si no existe perfil de cliente para el usuario
     */
    public Integer getClienteIdFromAuth(Authentication authentication) {
        String email = authentication.getName();
        return clienteRepository.findByUsuario_Email(email)
                .map(Cliente::getId)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "No se encontró un perfil de cliente para el usuario actual."
                ));
    }

    /**
     * ✅ MEDIO-002 FIX: Obtiene la entidad Cliente completa del usuario autenticado
     *
     * @param authentication Contexto de autenticación
     * @return Entidad Cliente completa
     * @throws ResourceNotFoundException si no existe perfil de cliente
     */
    public Cliente getClienteFromAuth(Authentication authentication) {
        String email = authentication.getName();
        return clienteRepository.findByUsuario_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "No se encontró un perfil de cliente para el usuario actual."
                ));
    }

    /**
     * ✅ MEDIO-002 FIX: Obtiene el email del usuario autenticado
     *
     * @param authentication Contexto de autenticación
     * @return Email del usuario autenticado
     */
    public String getEmailFromAuth(Authentication authentication) {
        return authentication.getName();
    }
}
