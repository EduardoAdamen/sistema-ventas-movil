package com.eduardo.ecommerce.model.dto;

import lombok.Builder;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Data
@Builder
public class ClienteDetalleDto implements Serializable {
    // Información básica del cliente
    private Integer id;
    private String nombre;
    private String apellido;
    private String telefono;
    private String email;
    private Date fechaRegistro;
    private String registrationChannel;
    private Boolean enabled;

    // Estadísticas
    private Long totalCompras;
    private Double montoTotalGastado;
    private Date ultimaCompra;
    private String estadoUltimoPedido;

    // Historial de pedidos
    private List<PedidoResumenDto> historialPedidos;
}