package com.eduardo.ecommerce.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "carritos")
public class Carrito implements Serializable {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Carrito carrito = (Carrito) o;
        return id != null && id.equals(carrito.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY) // OPTIMIZACIÓN: FetchType.LAZY
    @JoinColumn(name = "cliente_id", nullable = false, unique = true)
    @JsonIgnore // Evita exponer cliente y ciclos en JSON
    private Cliente cliente;

    @OneToMany(mappedBy = "carrito", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ItemCarrito> items = new ArrayList<>();

    /**
     * Auditoría: fecha de última actualización
     * Mapeada a la columna `fecha_actualizacion`
     */
    @Column(name = "fecha_actualizacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaActualizacion;

    /**
     * Auditoría: fecha de creación (no actualizable)
     * Mapeada a la columna `fecha_creacion`
     */
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;

    /**
     * Versión para optimistic locking
     */
    @Version
    private Long version;

    // -----------------------
    // Callbacks de persistencia
    // -----------------------
    @PrePersist
    protected void onCreate() {
        Date now = new Date();
        this.fechaCreacion = now;
        this.fechaActualizacion = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.fechaActualizacion = new Date();
    }

    // -----------------------
    // Métodos transitorios / helpers
    // -----------------------

    /**
     * Indica si el carrito excede el límite de items distintos (p. ej. 50)
     */
    @Transient
    public boolean excedeLimiteItems() {
        return this.items != null && this.items.size() >= 50;
    }

    /**
     * Calcula el total monetario del carrito (sumatoria de precio * cantidad).
     * Retorna BigDecimal.ZERO si no hay items o precios nulos.
     */
    @Transient
    public BigDecimal calcularTotal() {
        if (this.items == null || this.items.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return this.items.stream()
                .map(item -> {
                    if (item.getProducto() == null || item.getProducto().getPrecio() == null || item.getCantidad() == null) {
                        return BigDecimal.ZERO;
                    }
                    return item.getProducto().getPrecio().multiply(BigDecimal.valueOf(item.getCantidad()));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Cuenta la suma de cantidades de todos los items en el carrito.
     */
    @Transient
    public int contarTotalItems() {
        if (this.items == null) return 0;
        return this.items.stream()
                .mapToInt(item -> item.getCantidad() != null ? item.getCantidad() : 0)
                .sum();
    }
}
