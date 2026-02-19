package com.eduardo.ecommerce.model.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import lombok.*;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * ✅ ALTO-005 FIX: Entidad Producto con validaciones de stock completas
 */

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "productos", indexes = {
        @Index(name = "idx_productos_categoria", columnList = "categoria_id"),
        @Index(name = "idx_productos_marca", columnList = "marca_id"),
        @Index(name = "idx_productos_stock", columnList = "stock"),
        @Index(name = "idx_productos_precio", columnList = "precio")
})
public class Producto implements Serializable {
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Producto producto = (Producto) o;
        return id != null && id.equals(producto.id);
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", updatable = false)
    private Integer id;


    @Column(name = "sku", nullable = false, unique = true, length = 50)
    private String sku;

    @Column(name = "codigo_barras", unique = true, length = 50)
    private String codigoBarras;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "descripcion", nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "precio", nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(name = "peso", precision = 10, scale = 3)
    private BigDecimal peso;

    @Column(name = "dimensiones", length = 100)
    private String dimensiones;

    // ✅ ALTO-005 FIX: Validación a nivel de entity para doble protección
    @Column(name = "stock", nullable = false)
    @Min(value = 0, message = "El stock no puede ser negativo")
    private Integer stock;

    @Column(name = "stock_minimo")
    private Integer stockMinimo;

    @Column(name = "unidad_medida", length = 30)
    private String unidadMedida;

    @Column(name = "imagen_url")
    private String imagenUrl;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    @Column(name = "destacado", nullable = false)
    private Boolean destacado = false;

    @Column(name = "oferta", nullable = false)
    private Boolean oferta = false;

    @Column(name = "tags", length = 255)
    private String tags;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private java.util.Date fechaCreacion;

    @Column(name = "fecha_actualizacion")
    @Temporal(TemporalType.TIMESTAMP)
    private java.util.Date fechaActualizacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marca_id")
    private Marca marca;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    /**
     * ✅ LOCKING OPTIMISTA: Campo de versión para control de concurrencia
     *
     * Hibernate incrementa automáticamente este campo en cada actualización.
     * Si dos transacciones intentan modificar el mismo producto simultáneamente,
     * solo una tendrá éxito y la otra lanzará OptimisticLockException.
     *
     * Esto previene:
     * - Actualizaciones perdidas (lost updates)
     * - Escrituras fantasma (phantom writes)
     * - Inconsistencias de datos
     *
     * IMPORTANTE: No modificar manualmente este campo
     */
    @Version
    @Column(name = "version")
    private Long version;

    /**
     * Método auxiliar para verificar si hay stock disponible
     */
    @Transient
    public boolean tieneStock(Integer cantidadRequerida) {
        return this.stock != null && this.stock >= cantidadRequerida;
    }

    /**
     * ✅ ALTO-005 FIX: Método helper para decrementar stock de forma segura
     */
    @Transient
    public void decrementarStock(Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser un número positivo");
        }
        if (this.stock == null || this.stock < cantidad) {
            throw new IllegalStateException(
                String.format("Stock insuficiente. Disponible: %d, Requerido: %d",
                             this.stock != null ? this.stock : 0, cantidad)
            );
        }
        this.stock -= cantidad;
    }

    /**
     * ✅ ALTO-005 FIX: Método helper para incrementar stock de forma segura
     */
    @Transient
    public void incrementarStock(Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser un número positivo");
        }
        if (this.stock == null) {
            this.stock = cantidad;
        } else {
            // Verificar que no exceda el límite máximo
            if (this.stock + cantidad > 999999) {
                throw new IllegalStateException(
                    String.format("El stock resultante (%d) excedería el límite máximo de 999,999 unidades",
                                 this.stock + cantidad)
                );
            }
            this.stock += cantidad;
        }
    }

    /**
     * ✅ ALTO-005 FIX: Validación de stock antes de persistir
     */

    @PrePersist
    protected void onCreate() {
        this.fechaCreacion = new java.util.Date();
        this.fechaActualizacion = new java.util.Date();
        validateStock();
    }

    @PreUpdate
    protected void onUpdate() {
        this.fechaActualizacion = new java.util.Date();
        validateStock();
    }

    protected void validateStock() {
        if (this.stock != null && this.stock < 0) {
            throw new IllegalStateException("El stock no puede ser negativo: " + this.stock);
        }
    }

    /**
     * Método auxiliar para verificar si el stock está bajo
     */
    @Transient
    public boolean tieneStockBajo() {
        return this.stock != null && this.stock > 0 && this.stock <= 5;
    }

    /**
     * Método auxiliar para verificar si el producto está agotado
     */
    @Transient
    public boolean estaAgotado() {
        return this.stock == null || this.stock == 0;
    }
}