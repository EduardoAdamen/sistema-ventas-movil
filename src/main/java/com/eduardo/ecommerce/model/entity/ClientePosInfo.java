package com.eduardo.ecommerce.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "clientes_pos_info")
public class ClientePosInfo implements Serializable {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ClientePosInfo that = (ClientePosInfo) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne
    @JoinColumn(name = "cliente_id", nullable = false, unique = true)
    private Cliente cliente;


    // Un cliente POS tiene UNA sola categoría asignada (o ninguna/null)

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id")
    private CategoriaCliente categoria;

    // --- DATOS FISCALES (MX) ---
    @Column(name = "rfc", length = 13)
    private String rfc;

    @Column(name = "razon_social", length = 200)
    private String razonSocial;

    @Column(name = "regimen_fiscal", length = 5)
    private String regimenFiscal;

    @Column(name = "codigo_postal", length = 5)
    private String codigoPostal;

    @Column(name = "direccion_fiscal", columnDefinition = "TEXT")
    private String direccionFiscal;

    @Column(name = "uso_cfdi", length = 5)
    private String usoCfdi;

    @Column(name = "email_facturacion", length = 150)
    private String emailFacturacion;

    // --- DATOS OPERATIVOS ---
    @Column(name = "notas", columnDefinition = "TEXT")
    private String notas;

    @Column(name = "vendedor_asignado", length = 100)
    private String vendedorAsignado;

    @Column(name = "es_frecuente")
    @Builder.Default
    private Boolean esFrecuente = false;

    @Column(name = "descuento_preferencial", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal descuentoPreferencial = BigDecimal.ZERO;
}