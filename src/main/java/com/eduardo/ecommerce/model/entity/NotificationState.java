package com.eduardo.ecommerce.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "notification_state", indexes = {
        @Index(name = "idx_notification_state_username", columnList = "username")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationState {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotificationState that = (NotificationState) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Username del admin (campo único)
     */
    @Column(name = "username", nullable = false, unique = true, length = 150)
    private String username;

    /**
     * Última vez que el usuario chequeó clientes online
     */
    @Column(name = "last_checked_clientes")
    private Instant lastCheckedClientes;

    /**
     * Última vez que el usuario chequeó pedidos online
     */
    @Column(name = "last_checked_pedidos_online")
    private Instant lastCheckedPedidosOnline;

    /**
     * Última vez que el usuario chequeó pedidos POS
     */
    @Column(name = "last_checked_pedidos_pos")
    private Instant lastCheckedPedidosPOS;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
