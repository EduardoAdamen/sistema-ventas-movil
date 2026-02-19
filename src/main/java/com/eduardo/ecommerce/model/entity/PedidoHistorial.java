package com.eduardo.ecommerce.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.util.Date;

/**
 * ✅ ALTO-012 FIX: Entidad para auditoría de cambios de estado de pedidos
 *
 * Registra todos los cambios de estado con:
 * - Estado anterior y nuevo
 * - Usuario que hizo el cambio
 * - Timestamp del cambio
 * - IP de origen
 * - Notas adicionales
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "pedidos_historial", indexes = {
    @Index(name = "idx_historial_pedido", columnList = "pedido_id"),
    @Index(name = "idx_historial_fecha", columnList = "fecha_cambio"),
    @Index(name = "idx_historial_usuario", columnList = "usuario_cambio"),
    @Index(name = "idx_historial_estado", columnList = "estado_nuevo")
})
public class PedidoHistorial implements Serializable {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PedidoHistorial that = (PedidoHistorial) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @Column(name = "estado_anterior", length = 50)
    private String estadoAnterior;

    @Column(name = "estado_nuevo", nullable = false, length = 50)
    private String estadoNuevo;

    @Column(name = "fecha_cambio", nullable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCambio;

    @Column(name = "usuario_cambio", length = 100)
    private String usuarioCambio;

    @Column(name = "ip_origen", length = 50)
    private String ipOrigen;

    @Column(name = "notas", columnDefinition = "TEXT")
    private String notas;

    @Column(name = "tipo_cambio", length = 30)
    @Builder.Default
    private String tipoCambio = "ESTADO";

    @PrePersist
    protected void onCreate() {
        if (this.fechaCambio == null) {
            this.fechaCambio = new Date();
        }
    }
}
