package com.eduardo.ecommerce.model.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.*;

/**
 * ✅ ALTO-006 FIX: Entidad Pedido con índices optimizados para performance
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "pedidos", indexes = {
    // ALTO-006 FIX: Índices para optimizar consultas frecuentes por fecha
    @Index(name = "idx_pedidos_fecha_creacion", columnList = "fecha_creacion DESC"),
    @Index(name = "idx_pedidos_cliente_fecha", columnList = "cliente_id, fecha_creacion DESC"),
    @Index(name = "idx_pedidos_estado_fecha", columnList = "estado, fecha_creacion DESC"),
    @Index(name = "idx_pedidos_canal_fecha", columnList = "channel, fecha_creacion DESC")
})
public class Pedido implements Serializable {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Pedido pedido = (Pedido) o;
        return id != null && id.equals(pedido.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Integer id;

    @Column(name = "fecha_creacion", nullable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;

    @Column(name = "estado", nullable = false, length = 50)
    private String estado;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "channel", nullable = false)
    @Enumerated(EnumType.STRING)
    private OrderChannel channel;

    @ManyToOne
    @JoinColumn(name = "cliente_id", nullable = false)
    @JsonBackReference("cliente-pedidos")
    private Cliente cliente;

    // ✅ CAMBIO CRÍTICO: Ahora direccion_id es NULLABLE
    // Solo obligatorio para channel = ONLINE
    @ManyToOne
    @JoinColumn(name = "direccion_id", nullable = true)
    private Direccion direccion;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @JsonManagedReference("pedido-detalle")
    private Set<DetallePedido> detalle = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        this.fechaCreacion = new Date();
        if (this.estado == null) {
            this.estado = "PENDIENTE";
        }
        // Agrega la validación aquí para PrePersist
        if (this.channel == OrderChannel.ONLINE && this.direccion == null) {
            throw new IllegalStateException("Las ventas ONLINE requieren una dirección de envío");
        }
        // ✅ MEDIO-004 FIX: Validación para POS con dirección especificada
        if (this.channel == OrderChannel.POS && this.direccion != null) {
            // Nota: POS normalmente no requiere dirección, pero se permite por flexibilidad
        }
    }

    /**
     * Valida que la dirección sea obligatoria para ventas online
     * Lanza IllegalStateException si hay inconsistencia
     */
    @PreUpdate
    protected void validateDireccion() {
        if (this.channel == OrderChannel.ONLINE && this.direccion == null) {
            throw new IllegalStateException(
                    "Las ventas ONLINE requieren una dirección de envío"
            );
        }
        // Advertencia: ventas POS con dirección (no es error, pero inusual)
        if (this.channel == OrderChannel.POS && this.direccion != null) {
            // Log warning o simplemente permitir
            // En algunos casos POS podría tener dirección si hay envío posterior
        }
    }

    /**
     * Método auxiliar para verificar si es venta online
     */
    @Transient
    public boolean isOnlineOrder() {
        return this.channel == OrderChannel.ONLINE;
    }

    /**
     * Método auxiliar para verificar si es venta POS
     */
    @Transient
    public boolean isPosOrder() {
        return this.channel == OrderChannel.POS;
    }

    /**
     * Método auxiliar para verificar si requiere dirección
     */
    @Transient
    public boolean requiresDireccion() {
        return this.channel == OrderChannel.ONLINE;
    }
}