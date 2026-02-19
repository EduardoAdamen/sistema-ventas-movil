package com.eduardo.ecommerce.model.dto;

import com.eduardo.ecommerce.model.entity.OrderChannel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

/**
 * MEDIO-010 FIX: DTO para exponer metadatos de canales de venta
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderChannelDto implements Serializable {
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
