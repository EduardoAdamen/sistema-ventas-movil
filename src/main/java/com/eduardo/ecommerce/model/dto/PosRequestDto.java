package com.eduardo.ecommerce.model.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * DTO para registrar ventas en punto de venta (POS)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PosRequestDto {

    @NotNull(message = "El ID del cliente es obligatorio")
    private Integer clienteId;

    /**
     * Dirección OPCIONAL para ventas POS
     * - null: Cliente se lleva el producto (caso normal)
     * - con valor: Se enviará posteriormente al domicilio
     */
    private Integer direccionId;

    @NotEmpty(message = "Debe haber al menos un artículo para registrar la venta")
    private List<ItemVentaDto> items;

    /**
     * Código de descuento opcional
     */
    private String codigoDescuento;
}