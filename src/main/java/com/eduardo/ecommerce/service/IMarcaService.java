package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.MarcaDto;
import com.eduardo.ecommerce.model.entity.Marca;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IMarcaService {

    Page<MarcaDto> listAll(Pageable pageable);

    MarcaDto save(MarcaDto marcaDto);

    MarcaDto findById(Integer id);

    MarcaDto update(Integer id, MarcaDto marcaDto);
    Marca findEntityById(Integer id);

    // CORREGIDO: La firma debe coincidir con la implementación del servicio
    // El controlador pasa el ID, y el servicio busca la entidad antes de borrarla.
    void delete(Integer id);

    boolean existsById(Integer id);
}