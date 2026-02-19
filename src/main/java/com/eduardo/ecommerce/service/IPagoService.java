package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.entity.Pedido;

public interface IPagoService {

    /**
     * Simula el procesamiento de un pago y devuelve el estado resultante.
     * En producción, esto haría una llamada externa.
     * @param pedido El pedido a procesar.
     * @return El nuevo estado del pedido (ej: "PAGADO", "PENDIENTE", "FALLIDO").
     */
    String procesarPago(Pedido pedido);
}