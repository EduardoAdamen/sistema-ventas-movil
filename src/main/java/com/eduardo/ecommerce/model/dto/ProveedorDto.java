package com.eduardo.ecommerce.model.dto;

import lombok.Data;

import java.util.Date;

@Data
public class ProveedorDto {
    private Integer id;
    private String nombre;
    private String contactoPrincipal;
    private String emailContacto;
    private String telefonoContacto;
    private String direccion;
    private String rfc;
    private Date fechaRegistro;
    private String notas;
}
