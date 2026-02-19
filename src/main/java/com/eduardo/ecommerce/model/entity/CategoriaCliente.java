package com.eduardo.ecommerce.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "categorias_cliente")
public class CategoriaCliente implements Serializable {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CategoriaCliente that = (CategoriaCliente) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 50)
    private String nombre; // Ej: VIP, Mayorista

    @Column(nullable = false, length = 20, unique = true)
    private String clave;

    @Column(length = 20)
    private String color;

    @Column(columnDefinition = "TEXT")
    private String descripcion;
}