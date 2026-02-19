package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.DireccionDto;
import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.model.entity.Direccion;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.repository.DireccionRepository;
import com.eduardo.ecommerce.service.IDireccionService;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DireccionServiceImpl implements IDireccionService {

    private final DireccionRepository direccionRepository;
    private final ClienteRepository clienteRepository;

    public DireccionServiceImpl(DireccionRepository direccionRepository, ClienteRepository clienteRepository) {
        this.direccionRepository = direccionRepository;
        this.clienteRepository = clienteRepository;
    }

    /**
     * Obtiene el cliente asociado al usuario autenticado.
     * Este es el método central de la solución de seguridad.
     */
    private Cliente getClienteFromAuth(Authentication authentication) {
        String userEmail = authentication.getName();
        return clienteRepository.findByUsuario_Email(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("El perfil del cliente no fue encontrado para el usuario autenticado."));
    }

    @Transactional(readOnly = true)
    @Override
    public List<DireccionDto> listByAuth(Authentication authentication) {
        Cliente cliente = getClienteFromAuth(authentication);
        List<Direccion> direcciones = direccionRepository.findByCliente(cliente);
        return direcciones.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    @Override
    public DireccionDto findByIdAndAuth(Integer id, Authentication authentication) {
        Cliente cliente = getClienteFromAuth(authentication);
        Direccion direccion = direccionRepository.findByIdAndCliente(id, cliente)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la dirección con ID " + id + " o no pertenece al usuario."));
        return mapToDto(direccion);
    }
    
    @Transactional
    @Override
    public DireccionDto save(DireccionDto direccionDto, Authentication authentication) {
        Cliente cliente = getClienteFromAuth(authentication);

        if (Boolean.TRUE.equals(direccionDto.getEsPredeterminada())) {
            direccionRepository.desmarcarTodasPredeterminadas(cliente.getId());
        }

        Direccion direccion = Direccion.builder()
                .id(direccionDto.getId())
                .calle(direccionDto.getCalle())
                .ciudad(direccionDto.getCiudad())
                .codigoPostal(direccionDto.getCodigoPostal())
                .pais(direccionDto.getPais())
                .esPredeterminada(Boolean.TRUE.equals(direccionDto.getEsPredeterminada()))
                .cliente(cliente) // Asociar con el cliente autenticado
                .build();

        Direccion direccionGuardada = direccionRepository.save(direccion);
        return mapToDto(direccionGuardada);
    }

    @Transactional
    @Override
    public void deleteByIdAndAuth(Integer id, Authentication authentication) {
        Cliente cliente = getClienteFromAuth(authentication);
        Direccion direccion = direccionRepository.findByIdAndCliente(id, cliente)
                .orElseThrow(() -> new ResourceNotFoundException("No se pudo eliminar la dirección con ID " + id + " porque no se encontró o no pertenece al usuario."));
        
        direccionRepository.delete(direccion);
    }

    @Transactional(readOnly = true)
    @Override
    public Direccion findEntityById(Integer id) {
        return direccionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("dirección", "id", id));
    }

    private DireccionDto mapToDto(Direccion direccion) {
        return DireccionDto.builder()
                .id(direccion.getId())
                .calle(direccion.getCalle())
                .ciudad(direccion.getCiudad())
                .codigoPostal(direccion.getCodigoPostal())
                .pais(direccion.getPais())
                .clienteId(direccion.getCliente() != null ? direccion.getCliente().getId() : null)
                .esPredeterminada(Boolean.TRUE.equals(direccion.getEsPredeterminada()))
                .build();
    }
}
