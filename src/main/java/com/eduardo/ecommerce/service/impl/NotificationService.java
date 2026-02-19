package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.model.dto.NotificationStatsDto;
import com.eduardo.ecommerce.model.entity.OrderChannel;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.repository.PedidoRepository;
import com.eduardo.ecommerce.service.NotificationStateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.Date;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final ClienteRepository clienteRepository;
    private final PedidoRepository pedidoRepository;
    private final NotificationStateService notificationStateService;

    /**
     * Zona horaria configurable del servidor/app. Default UTC si no especificas.
     * Configurar en application.properties: app.timezone=America/Mexico_City
     */
    @Value("${app.timezone:UTC}")
    private String appTimeZone;

    /**
     * Obtiene los contadores NUEVOS para el usuario especificado.
     * Cacheable por username para reducir carga (TTL controlado por CacheConfig/Caffeine).
     *
     * Nota: la caché se invalida cuando el usuario hace ACK (ver métodos mark* con @CacheEvict).
     */
    @Cacheable(cacheNames = "notificationStats", key = "#username")
    @Transactional(readOnly = true)
    public NotificationStatsDto getNotificationStatsForUser(String username) {
        long start = System.nanoTime();
        ZoneId zone = ZoneId.of(appTimeZone);
        try {
            NotificationStateService.State state = notificationStateService.getStateForUser(username);

            Instant nowInstant = Instant.now(Clock.system(zone));
            Date now = Date.from(nowInstant);

            Date clientesSince = (state != null && state.lastCheckedClientes != null)
                    ? Date.from(state.lastCheckedClientes)
                    : getStartOfDay(zone);

            Date pedidosOnlineSince = (state != null && state.lastCheckedPedidosOnline != null)
                    ? Date.from(state.lastCheckedPedidosOnline)
                    : getStartOfDay(zone);

            Date pedidosPOSSince = (state != null && state.lastCheckedPedidosPOS != null)
                    ? Date.from(state.lastCheckedPedidosPOS)
                    : getStartOfDay(zone);

            // contar clientes ONLINE desde clientesSince hasta ahora
            long clientesDesde = clienteRepository.countByRegistrationChannelAndFechaRegistroBetween(
                    OrderChannel.ONLINE,
                    clientesSince,
                    now
            );

            // contar pedidos online desde pedidosOnlineSince hasta ahora (filtrando estados relevantes)
            long pedidosOnline = pedidoRepository.countByChannelAndEstadoInAndFechaCreacionBetween(
                    OrderChannel.ONLINE,
                    java.util.List.of("PENDIENTE_PAGO", "PAGADO"),
                    pedidosOnlineSince,
                    now
            );

            // contar pedidos POS desde pedidosPOSSince hasta ahora
            long pedidosPOS = pedidoRepository.countByChannelAndFechaCreacionBetween(
                    OrderChannel.POS,
                    pedidosPOSSince,
                    now
            );

            NotificationStatsDto dto = NotificationStatsDto.builder()
                    .nuevosClientesOnline(safeIntCast(clientesDesde))
                    .nuevosPedidosOnline(safeIntCast(pedidosOnline))
                    .nuevosPedidosPOS(safeIntCast(pedidosPOS))
                    .clientesRegistradosHoy(safeIntCast(clientesDesde))
                    .pedidosHoy(safeIntCast(pedidosOnline + pedidosPOS))
                    .build();

            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            log.debug("getNotificationStatsForUser username={} result={} took {}ms", username, dto, elapsedMs);

            return dto;
        } catch (Exception ex) {
            log.error("Error calculando NotificationStats para user={}", username, ex);
            return NotificationStatsDto.builder()
                    .nuevosClientesOnline(0)
                    .nuevosPedidosOnline(0)
                    .nuevosPedidosPOS(0)
                    .clientesRegistradosHoy(0)
                    .pedidosHoy(0)
                    .build();
        }
    }

    /**
     * Marca como leídos (actualiza lastChecked) para clientes online del user.
     * Invalida la caché para ese usuario.
     */
    @Transactional
    @CacheEvict(cacheNames = "notificationStats", key = "#username")
    public void markClientesOnlineAsRead(String username) {
        notificationStateService.markClientesRead(username, Instant.now(Clock.system(ZoneId.of(appTimeZone))));
        log.debug("Usuario {} marcó clientes online como leídos", username);
    }

    @Transactional
    @CacheEvict(cacheNames = "notificationStats", key = "#username")
    public void markPedidosOnlineAsRead(String username) {
        notificationStateService.markPedidosOnlineRead(username, Instant.now(Clock.system(ZoneId.of(appTimeZone))));
        log.debug("Usuario {} marcó pedidos online como leídos", username);
    }

    @Transactional
    @CacheEvict(cacheNames = "notificationStats", key = "#username")
    public void markPedidosPOSAsRead(String username) {
        notificationStateService.markPedidosPOSRead(username, Instant.now(Clock.system(ZoneId.of(appTimeZone))));
        log.debug("Usuario {} marcó pedidos POS como leídos", username);
    }

    private Date getStartOfDay(ZoneId zone) {
        LocalDate today = LocalDate.now(zone);
        Instant instant = today.atStartOfDay(zone).toInstant();
        return Date.from(instant);
    }

    /**
     * Convierte long a int de forma segura (cap a Integer.MAX_VALUE).
     */
    private int safeIntCast(long value) {
        if (value >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
        if (value <= Integer.MIN_VALUE) return Integer.MIN_VALUE;
        return (int) value;
    }
}
