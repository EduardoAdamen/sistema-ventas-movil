package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.ChangePasswordRequestDto;
import com.eduardo.ecommerce.model.dto.ClienteDto;
import com.eduardo.ecommerce.model.dto.ClienteUpdateDto; // NUEVO IMPORT
import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.service.IClienteService; // NUEVO IMPORT
import com.eduardo.ecommerce.service.IUsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/perfil")
public class PerfilController {

    private final ClienteRepository clienteRepository;
    private final IUsuarioService usuarioService;
    private final IClienteService clienteService; // INYECTAR SERVICIO

    public PerfilController(ClienteRepository clienteRepository, IUsuarioService usuarioService, IClienteService clienteService) {
        this.clienteRepository = clienteRepository;
        this.usuarioService = usuarioService;
        this.clienteService = clienteService; // ASIGNAR
    }

    // GET /me (Tu código existente)
    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ClienteDto> getMyInfo() {
        String userEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        Cliente cliente = clienteRepository.findByUsuario_Email(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil de cliente no encontrado para el usuario actual."));

        ClienteDto responseDto = ClienteDto.builder()
                .id(cliente.getId())
                .nombre(cliente.getNombre())
                .apellido(cliente.getApellido())
                .telefono(cliente.getTelefono())
                .fechaRegistro(cliente.getFechaRegistro())
                .build();

        return ResponseEntity.ok(responseDto);
    }

    // ----------------------------------------------------
    // NUEVO: PUT /me - Actualizar datos de perfil
    // ----------------------------------------------------
    @PutMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<MensajeResponse> updateMyInfo(@RequestBody @Valid ClienteUpdateDto updateDto) {
        // 1. Obtener el email del usuario autenticado
        String userEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        // 2. Buscar la entidad Cliente asociada
        Cliente cliente = clienteRepository.findByUsuario_Email(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Perfil de cliente no encontrado."));

        // 3. Aplicar los cambios del DTO a la entidad
        cliente.setNombre(updateDto.getNombre());
        cliente.setApellido(updateDto.getApellido());
        cliente.setTelefono(updateDto.getTelefono());

        // 4. Guardar la entidad (usando el método save(Cliente cliente) que ya agregaste a IClienteService)
        clienteService.save(cliente);

        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .success(true)
                        .message("Datos de perfil actualizados correctamente.")
                        .build()
        );
    }

    // PUT /change-password (Tu código existente)
    @PutMapping("/change-password")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<MensajeResponse> changePassword(@RequestBody @Valid ChangePasswordRequestDto request, Authentication authentication) {
        usuarioService.changePassword(authentication, request);
        return ResponseEntity.ok(
                MensajeResponse.builder()
                        .success(true)
                        .message("Contraseña actualizada correctamente.")
                        .build()
        );
    }
}