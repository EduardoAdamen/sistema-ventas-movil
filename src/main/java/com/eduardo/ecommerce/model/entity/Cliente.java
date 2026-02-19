package com.eduardo.ecommerce.model.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import java.io.Serializable;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

/**
 * ✅ ALTO-002 FIX: Agregadas anotaciones @BatchSize para optimizar lazy loading
 * y prevenir queries N+1 cuando se accede a colecciones de pedidos/reseñas
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "clientes")
public class Cliente implements Serializable {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Cliente cliente = (Cliente) o;
        return id != null && id.equals(cliente.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 100)
    private String apellido;

    @Column(name = "telefono", length = 20)
    private String telefono;


    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "usuario_id", nullable = true, unique = true)
    private Usuario usuario;

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaRegistro;

    @Column(name = "registration_channel", nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private OrderChannel registrationChannel = OrderChannel.ONLINE;

    @Column(nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @OneToOne(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    private ClientePosInfo posInfo;

    @Column(name = "creado_por", length = 100)
    private String creadoPor;

    @Column(name = "actualizado_por", length = 100)
    private String actualizadoPor;

    @Column(name = "fecha_actualizacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaActualizacion;

    // ✅ ALTO-002 FIX: @BatchSize optimiza lazy loading de pedidos
    // Carga pedidos en lotes de 20 para evitar N+1 queries
    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonManagedReference("cliente-pedidos")
    @BatchSize(size = 20)
    @Builder.Default
    private Set<Pedido> pedidos = new HashSet<>();

    // ✅ ALTO-002 FIX: @BatchSize optimiza lazy loading de reseñas
    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonManagedReference("cliente-resenias")
    @BatchSize(size = 20)
    @Builder.Default
    private Set<Resenia> resenias = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        this.fechaRegistro = new Date();
    }

    @PreUpdate
    protected void onUpdate() {
        this.fechaActualizacion = new Date();
    }


    @Transient
    public boolean isPosClient() {
        return this.registrationChannel == OrderChannel.POS;
    }


    @Transient
    public boolean isOnlineClient() {
        return this.registrationChannel == OrderChannel.ONLINE;
    }

}