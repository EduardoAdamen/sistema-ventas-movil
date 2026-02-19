# 🟢 MEDIO #015: Revisar @Data en Entidades JPA

## Problema
```java
@Data // Genera equals/hashCode usando TODOS los campos
@Entity
public class Producto implements Serializable {
    // Puede causar:
    // - LazyInitializationException en equals/hashCode
    // - StackOverflow con relaciones bidireccionales
    // - Performance issues con colecciones grandes
}
```

## Solución

### 1. Reemplazar @Data por anotaciones específicas
```java
// ANTES (problemático)
@Data
@Entity
public class Producto { ... }

// DESPUÉS (correcto)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
public class Producto implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // ... otros campos

    // equals/hashCode basados SOLO en ID (o campo de negocio único)
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Producto producto = (Producto) o;
        return id != null && id.equals(producto.id);
    }

    @Override
    public int hashCode() {
        // Constante para entidades nuevas (sin ID)
        // Consistente después de persistir
        return getClass().hashCode();
    }

    // toString sin relaciones lazy
    @Override
    public String toString() {
        return "Producto{" +
                "id=" + id +
                ", nombre='" + nombre + '\'' +
                ", precio=" + precio +
                '}';
    }
}
```

### 2. Alternativa con @EqualsAndHashCode de Lombok
```java
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"categoria", "marca"}) // Excluir relaciones lazy
@EqualsAndHashCode(onlyExplicitlyIncluded = true) // Solo campos marcados
@Entity
public class Producto implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include // Solo ID en equals/hashCode
    private Integer id;

    // ... resto de campos sin @EqualsAndHashCode.Include
}
```

### 3. Entidades a revisar
- [ ] Producto.java
- [ ] Pedido.java
- [ ] Cliente.java
- [ ] Usuario.java
- [ ] Categoria.java
- [ ] Marca.java
- [ ] Direccion.java
- [ ] Carrito.java
- [ ] ItemCarrito.java
- [ ] DetallePedido.java
- [ ] Resenia.java
- [ ] CodigoDescuento.java

## Verificación
```java
@Test
void producto_EqualsHashCode_DeberiaUsarSoloId() {
    Producto p1 = new Producto();
    p1.setId(1);
    p1.setNombre("Test");

    Producto p2 = new Producto();
    p2.setId(1);
    p2.setNombre("Diferente");

    // Deben ser iguales porque tienen mismo ID
    assertEquals(p1, p2);
    assertEquals(p1.hashCode(), p2.hashCode());
}
```

## Estimación: 2 horas

