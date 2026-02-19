package com.eduardo.ecommerce.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClientePosDto implements Serializable {

    private Integer id;
    private String nombre;
    private String apellido;
    private String telefono;
    private Date fechaRegistro;
    private String emailFacturacion;
    private Boolean activo;

    // Info POS
    private String rfc;
    private String razonSocial;
    private Boolean tieneDatosFiscales;

    private String notas;
    private String vendedorAsignado;
    private Boolean esFrecuente;
    private Double descuentoPreferencial;

    private CategoriaClienteDto categoria;

    // Estadísticas
    private Long totalCompras;
    private Double montoTotalGastado;
    private Date ultimaCompra;
    private String estadoUltimoPedido;
}