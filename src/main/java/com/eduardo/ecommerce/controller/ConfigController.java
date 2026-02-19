package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.OrderChannelDto;
import com.eduardo.ecommerce.model.entity.OrderChannel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * MEDIO-010 FIX: Controlador para configuración global y metadatos
 */
@RestController
@RequestMapping("/api/v1/config")
@RequiredArgsConstructor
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
