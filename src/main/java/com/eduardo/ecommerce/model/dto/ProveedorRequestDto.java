package com.eduardo.ecommerce.model.dto;

import lombok.Data;

@Data
public class ProveedorRequestDto {
    private String nombre;
    private String contactoPrincipal;
    private String emailContacto;
    private String telefonoContacto;
    private String direccion;
    private String rfc;
    private String notas;
}
