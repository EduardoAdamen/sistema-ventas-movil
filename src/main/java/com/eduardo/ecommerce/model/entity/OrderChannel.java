package com.eduardo.ecommerce.model.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * MEDIO-010 FIX: Enum OrderChannel extensible con metadata
 */
@Getter
@RequiredArgsConstructor
public enum OrderChannel {

    ONLINE("Online", "Pedidos desde la tienda web", true),
    POS("Punto de Venta", "Pedidos desde caja física", true),

    // Nuevos canales preparados para el futuro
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
        if (name == null) {
            return null;
        }
        for (OrderChannel channel : values()) {
            if (channel.name().equalsIgnoreCase(name)) {
                return channel;
            }
        }
        throw new IllegalArgumentException("Canal de venta no válido: " + name);
    }
}