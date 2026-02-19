package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.ReseniaDto;
import com.eduardo.ecommerce.model.dto.ReseniaResponseDto;
import com.eduardo.ecommerce.model.entity.Resenia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IReseniaService {

    Page<ReseniaResponseDto> listByProductoId(Integer productoId, Pageable pageable);

    ReseniaDto save(ReseniaDto reseniaDto, Integer clienteId);

    ReseniaDto findById(Integer id); // <-- CORREGIDO: Ahora devuelve DTO

    // El resto se mantiene igual...
    Resenia findEntityById(Integer id); // Asumo que tienes un método de soporte para DELETE
    void delete(Resenia resenia);
    boolean clienteHaCompradoProducto(Integer clienteId, Integer productoId);
    boolean existeReseniaDeCliente(Integer clienteId, Integer productoId);
}