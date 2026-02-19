package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.ProveedorDto;
import com.eduardo.ecommerce.model.dto.ProveedorRequestDto;
import com.eduardo.ecommerce.model.entity.Proveedor;
import com.eduardo.ecommerce.repository.ProveedorRepository;
import com.eduardo.ecommerce.service.IProveedorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProveedorServiceImpl implements IProveedorService {

    private final ProveedorRepository proveedorRepository;

    @Override
    public List<ProveedorDto> findAll() {
        return proveedorRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public ProveedorDto findById(Integer id) {
        Proveedor proveedor = proveedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con id: " + id));
        return toDto(proveedor);
    }

    @Override
    @Transactional
    public ProveedorDto save(ProveedorRequestDto proveedorRequestDto) {
        Proveedor proveedor = toEntity(proveedorRequestDto);
        return toDto(proveedorRepository.save(proveedor));
    }

    @Override
    @Transactional
    public ProveedorDto update(Integer id, ProveedorRequestDto proveedorRequestDto) {
        Proveedor proveedor = proveedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado con id: " + id));
        
        proveedor.setNombre(proveedorRequestDto.getNombre());
        proveedor.setContactoPrincipal(proveedorRequestDto.getContactoPrincipal());
        proveedor.setEmailContacto(proveedorRequestDto.getEmailContacto());
        proveedor.setTelefonoContacto(proveedorRequestDto.getTelefonoContacto());
        proveedor.setDireccion(proveedorRequestDto.getDireccion());
        proveedor.setRfc(proveedorRequestDto.getRfc());
        proveedor.setNotas(proveedorRequestDto.getNotas());

        return toDto(proveedorRepository.save(proveedor));
    }

    @Override
    @Transactional
    public void delete(Integer id) {
        if (!proveedorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Proveedor no encontrado con id: " + id);
        }
        proveedorRepository.deleteById(id);
    }

    private ProveedorDto toDto(Proveedor proveedor) {
        ProveedorDto dto = new ProveedorDto();
        dto.setId(proveedor.getId());
        dto.setNombre(proveedor.getNombre());
        dto.setContactoPrincipal(proveedor.getContactoPrincipal());
        dto.setEmailContacto(proveedor.getEmailContacto());
        dto.setTelefonoContacto(proveedor.getTelefonoContacto());
        dto.setDireccion(proveedor.getDireccion());
        dto.setRfc(proveedor.getRfc());
        dto.setFechaRegistro(proveedor.getFechaRegistro());
        dto.setNotas(proveedor.getNotas());
        return dto;
    }

    private Proveedor toEntity(ProveedorRequestDto dto) {
        Proveedor proveedor = new Proveedor();
        proveedor.setNombre(dto.getNombre());
        proveedor.setContactoPrincipal(dto.getContactoPrincipal());
        proveedor.setEmailContacto(dto.getEmailContacto());
        proveedor.setTelefonoContacto(dto.getTelefonoContacto());
        proveedor.setDireccion(dto.getDireccion());
        proveedor.setRfc(dto.getRfc());
        proveedor.setNotas(dto.getNotas());
        return proveedor;
    }
}
