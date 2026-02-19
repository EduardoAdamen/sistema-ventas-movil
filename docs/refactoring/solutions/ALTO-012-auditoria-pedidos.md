# 🟡 ALTO #012: Sistema de Auditoría de Pedidos

## Problema
```java
// TODO: Implementar auditoría aquí
log.info("Estado de pedido {} cambiado de {} a {}", id, estadoAnterior, nuevoEstado);
// Solo logging, no hay historial persistente
```

## Solución

### 1. Crear Entidad PedidoHistorial
```java
package com.eduardo.ecommerce.model.entity;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "pedidos_historial", indexes = {
    @Index(name = "idx_historial_pedido", columnList = "pedido_id"),
    @Index(name = "idx_historial_fecha", columnList = "fecha_cambio")
})
public class PedidoHistorial implements Serializable {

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

    @PrePersist
    protected void onCreate() {
        this.fechaCambio = new Date();
    }
}
```

### 2. Crear Migración SQL
```sql
-- V3__create_pedidos_historial.sql
CREATE TABLE IF NOT EXISTS pedidos_historial (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pedido_id INT NOT NULL,
    estado_anterior VARCHAR(50),
    estado_nuevo VARCHAR(50) NOT NULL,
    fecha_cambio TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_cambio VARCHAR(100),
    ip_origen VARCHAR(50),
    notas TEXT,
    
    CONSTRAINT fk_historial_pedido 
        FOREIGN KEY (pedido_id) REFERENCES pedidos(id),
    
    INDEX idx_historial_pedido (pedido_id),
    INDEX idx_historial_fecha (fecha_cambio)
);
```

### 3. Crear Repository
```java
package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.PedidoHistorial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PedidoHistorialRepository extends JpaRepository<PedidoHistorial, Long> {
    List<PedidoHistorial> findByPedidoIdOrderByFechaCambioDesc(Integer pedidoId);
}
```

### 4. Crear Service de Auditoría
```java
package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.model.entity.Pedido;
import com.eduardo.ecommerce.model.entity.PedidoHistorial;
import com.eduardo.ecommerce.repository.PedidoHistorialRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {

    private final PedidoHistorialRepository historialRepository;

    public AuditoriaService(PedidoHistorialRepository historialRepository) {
        this.historialRepository = historialRepository;
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarCambioEstado(Pedido pedido, String estadoAnterior, 
                                       String estadoNuevo, String usuario, String ip) {
        PedidoHistorial historial = PedidoHistorial.builder()
                .pedido(pedido)
                .estadoAnterior(estadoAnterior)
                .estadoNuevo(estadoNuevo)
                .usuarioCambio(usuario)
                .ipOrigen(ip)
                .build();

        historialRepository.save(historial);
    }
}
```

### 5. Integrar en PedidoServiceImpl
```java
@Transactional
public PedidoResponseDto actualizarEstado(Integer id, String nuevoEstado, 
                                           Authentication auth, HttpServletRequest request) {
    Pedido pedido = findById(id);
    String estadoAnterior = pedido.getEstado();
    pedido.setEstado(nuevoEstado.toUpperCase());
    pedidoRepository.save(pedido);

    // Registrar auditoría
    String usuario = auth != null ? auth.getName() : "SYSTEM";
    String ip = request != null ? request.getRemoteAddr() : "N/A";
    auditoriaService.registrarCambioEstado(pedido, estadoAnterior, nuevoEstado, usuario, ip);

    return PedidoMapper.toDto(pedido);
}
```

## Estimación: 4 horas

