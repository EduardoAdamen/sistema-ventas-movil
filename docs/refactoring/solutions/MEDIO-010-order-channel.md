# 🟢 MEDIO #010: Extensibilidad de OrderChannel

## Problema
```java
// OrderChannel.java
public enum OrderChannel {
    ONLINE,
    POS
    // ❓ ¿Qué pasa si se agrega APP_MOVIL, MARKETPLACE, etc.?
    // No hay metadata ni descripción
}
```

## Impacto
- Difícil agregar nuevos canales
- Sin descripción para UI
- Sin configuración por canal

---

## Solución

### Enum Mejorado con Metadata

```java
// OrderChannel.java
package com.eduardo.ecommerce.model.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrderChannel {

    ONLINE("Online", "Pedidos desde la tienda web", true),
    POS("Punto de Venta", "Pedidos desde caja física", true),
    
    // ✅ Fácil agregar nuevos canales
    MOBILE_APP("App Móvil", "Pedidos desde aplicación móvil", false),
    MARKETPLACE("Marketplace", "Pedidos desde MercadoLibre, Amazon, etc.", false),
    WHATSAPP("WhatsApp", "Pedidos por WhatsApp Business", false),
    CALL_CENTER("Call Center", "Pedidos telefónicos", false);

    private final String displayName;
    private final String description;
    private final boolean enabled;

    /**
     * Obtiene los canales habilitados para uso
     */
    public static OrderChannel[] enabledChannels() {
        return java.util.Arrays.stream(values())
            .filter(OrderChannel::isEnabled)
            .toArray(OrderChannel[]::new);
    }

    /**
     * Busca por nombre (case insensitive)
     */
    public static OrderChannel fromString(String name) {
        for (OrderChannel channel : values()) {
            if (channel.name().equalsIgnoreCase(name)) {
                return channel;
            }
        }
        throw new IllegalArgumentException("Canal de venta no válido: " + name);
    }
}
```

### DTO para Exposición en API

```java
// OrderChannelDto.java
package com.eduardo.ecommerce.model.dto;

import com.eduardo.ecommerce.model.entity.OrderChannel;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OrderChannelDto {
    private String code;
    private String displayName;
    private String description;
    private boolean enabled;

    public static OrderChannelDto fromEntity(OrderChannel channel) {
        return OrderChannelDto.builder()
            .code(channel.name())
            .displayName(channel.getDisplayName())
            .description(channel.getDescription())
            .enabled(channel.isEnabled())
            .build();
    }
}
```

### Endpoint para Listar Canales

```java
// ConfigController.java
@RestController
@RequestMapping("/api/v1/config")
public class ConfigController {

    @GetMapping("/order-channels")
    public ResponseEntity<List<OrderChannelDto>> getOrderChannels(
            @RequestParam(defaultValue = "true") boolean onlyEnabled) {
        
        OrderChannel[] channels = onlyEnabled 
            ? OrderChannel.enabledChannels() 
            : OrderChannel.values();

        List<OrderChannelDto> dtos = Arrays.stream(channels)
            .map(OrderChannelDto::fromEntity)
            .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }
}
```

### Respuesta de Ejemplo

```json
// GET /api/v1/config/order-channels
[
    {
        "code": "ONLINE",
        "displayName": "Online",
        "description": "Pedidos desde la tienda web",
        "enabled": true
    },
    {
        "code": "POS",
        "displayName": "Punto de Venta",
        "description": "Pedidos desde caja física",
        "enabled": true
    }
]
```

---

## Pasos de Implementación

1. [ ] Modificar enum OrderChannel con metadata
2. [ ] Crear OrderChannelDto
3. [ ] Crear endpoint /config/order-channels
4. [ ] Actualizar frontend para usar nombres dinámicos
5. [ ] Test

---

## Estimación: 1 hora

