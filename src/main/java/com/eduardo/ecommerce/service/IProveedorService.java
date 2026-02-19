package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.ProveedorDto;
import com.eduardo.ecommerce.model.dto.ProveedorRequestDto;

import java.util.List;

public interface IProveedorService {
    List<ProveedorDto> findAll();
    ProveedorDto findById(Integer id);
    ProveedorDto save(ProveedorRequestDto proveedorRequestDto);
    ProveedorDto update(Integer id, ProveedorRequestDto proveedorRequestDto);
    void delete(Integer id);
}
