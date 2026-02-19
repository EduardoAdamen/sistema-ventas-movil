package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.CarritoDto;
import com.eduardo.ecommerce.model.dto.ItemCarritoDto;

public interface ICarritoService {

    CarritoDto getOrCreateCarritoByClienteId(Integer clienteId);

    CarritoDto addItemToCarrito(Integer clienteId, ItemCarritoDto itemDto);


    CarritoDto updateItemCarrito(Integer clienteId, Integer itemId, Integer cantidad);

    void removeItemFromCarrito(Integer clienteId, Integer itemId);
    void clearCarrito(Integer clienteId);
}