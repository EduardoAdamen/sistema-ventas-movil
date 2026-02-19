package com.eduardo.ecommerce.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClientePosDetalleDto implements Serializable {

    private Integer id;
    private String nombre;
    private String apellido;
    private String telefono;
    private Date fechaRegistro;
    private Boolean activo;

    // Fiscales
    private String rfc;
    private String razonSocial;
    private String regimenFiscal;
    private String codigoPostal;
    private String direccionFiscal;
    private String usoCfdi;
    private String emailFacturacion;

    // Operativos
    private String notas;
    private String vendedorAsignado;
    private Boolean esFrecuente;
    private Double descuentoPreferencial;

    private CategoriaClienteDto categoria;

    // Stats
    private Long totalCompras;
    private Double montoTotalGastado;
    private Date ultimaCompra;
    private String estadoUltimoPedido;
    private Double ticketPromedio;

    private List<PedidoResumenDto> historialPedidos;

    private String creadoPor;
    private String actualizadoPor;
    private Date fechaActualizacion;
}