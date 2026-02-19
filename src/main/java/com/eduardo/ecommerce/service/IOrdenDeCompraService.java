package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.OrdenDeCompraDto;
import com.eduardo.ecommerce.model.dto.OrdenDeCompraRequestDto;

import java.util.List;

public interface IOrdenDeCompraService {
    List<OrdenDeCompraDto> findAll();
    OrdenDeCompraDto findById(Integer id);
    OrdenDeCompraDto save(OrdenDeCompraRequestDto ordenDeCompraRequestDto);
    OrdenDeCompraDto update(Integer id, OrdenDeCompraRequestDto ordenDeCompraRequestDto);
    void delete(Integer id);
    OrdenDeCompraDto receiveOrder(Integer id);
}
