package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.CodigoDescuentoDto;
import com.eduardo.ecommerce.model.entity.CodigoDescuento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ICodigoDescuentoService {

    // CRÍTICO: Debe devolver DTOs paginados
    Page<CodigoDescuentoDto> listAll(Pageable pageable);

    // CRÍTICO: Debe devolver DTO al guardar/actualizar
    CodigoDescuentoDto save(CodigoDescuentoDto codigoDescuentoDto);

    // CRÍTICO: Debe devolver DTO
    CodigoDescuentoDto findById(Integer id);
    CodigoDescuentoDto findByCodigo(String codigo);

    // Método de soporte para el borrado
    CodigoDescuento findEntityById(Integer id);

    void delete(CodigoDescuento codigoDescuento);
    boolean existsById(Integer id);
}