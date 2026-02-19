package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.model.entity.Pedido;
import com.eduardo.ecommerce.model.entity.PedidoHistorial;
import com.eduardo.ecommerce.repository.PedidoHistorialRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * ✅ ALTO-012 FIX: Servicio de auditoría para cambios de pedidos
 *
 * Maneja el registro asíncrono de cambios de estado de pedidos
 * con transacciones independientes para garantizar persistencia
 * incluso si la transacción principal falla.
 */
@Slf4j
@Service
public class AuditoriaService {

    private final PedidoHistorialRepository historialRepository;

    public AuditoriaService(PedidoHistorialRepository historialRepository) {
        this.historialRepository = historialRepository;
    }

    /**
     * ✅ ALTO-012 FIX: Registra cambio de estado de pedido de forma asíncrona
     *
     * Usa @Async("auditExecutor") para no bloquear el flujo principal
     * Usa REQUIRES_NEW para transacción independiente
     */
    @Async("auditExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarCambioEstado(Pedido pedido, String estadoAnterior,
                                       String estadoNuevo, String usuario, String ip) {
        registrarCambioEstado(pedido, estadoAnterior, estadoNuevo, usuario, ip, null);
    }

    /**
     * ✅ ALTO-012 FIX: Registra cambio de estado con notas adicionales
     */
    @Async("auditExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarCambioEstado(Pedido pedido, String estadoAnterior,
                                       String estadoNuevo, String usuario, String ip, String notas) {
        try {
            PedidoHistorial historial = PedidoHistorial.builder()
                    .pedido(pedido)
                    .estadoAnterior(estadoAnterior)
                    .estadoNuevo(estadoNuevo)
                    .usuarioCambio(usuario != null ? usuario : "SYSTEM")
                    .ipOrigen(ip != null ? ip : "N/A")
                    .notas(notas)
                    .tipoCambio("ESTADO")
                    .fechaCambio(new Date())
                    .build();

            historialRepository.save(historial);

            log.info("✅ Auditoría registrada | pedido={} | {}→{} | usuario={} | ip={}",
                    pedido.getId(), estadoAnterior, estadoNuevo, usuario, ip);

        } catch (Exception e) {
            // ❌ No queremos que falle la transacción principal si falla la auditoría
            log.error("❌ ERROR al registrar auditoría | pedido={} | {}→{} | error={}",
                    pedido.getId(), estadoAnterior, estadoNuevo, e.getMessage(), e);

            // ✅ Log estructurado para monitoreo
            log.error("AUDIT_FAILURE | pedido_id={} | estado_anterior={} | estado_nuevo={} | usuario={} | error_type={}",
                    pedido.getId(), estadoAnterior, estadoNuevo, usuario, e.getClass().getSimpleName());
        }
    }

    /**
     * ✅ ALTO-012 FIX: Registrar cambio genérico (no solo estado)
     */
    @Async("auditExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarCambio(Pedido pedido, String tipoCambio, String descripcion,
                                String usuario, String ip) {
        try {
            PedidoHistorial historial = PedidoHistorial.builder()
                    .pedido(pedido)
                    .estadoAnterior(null)
                    .estadoNuevo(descripcion)
                    .usuarioCambio(usuario != null ? usuario : "SYSTEM")
                    .ipOrigen(ip != null ? ip : "N/A")
                    .tipoCambio(tipoCambio)
                    .fechaCambio(new Date())
                    .build();

            historialRepository.save(historial);

            log.info("✅ Auditoría {} registrada | pedido={} | descripcion={} | usuario={}",
                    tipoCambio, pedido.getId(), descripcion, usuario);

        } catch (Exception e) {
            log.error("❌ ERROR al registrar auditoría {} | pedido={} | error={}",
                    tipoCambio, pedido.getId(), e.getMessage(), e);
        }
    }

    /**
     * ✅ Obtener historial de un pedido
     */
    @Transactional(readOnly = true)
    public List<PedidoHistorial> obtenerHistorial(Integer pedidoId) {
        return historialRepository.findByPedidoIdOrderByFechaCambioDesc(pedidoId);
    }

    /**
     * ✅ Obtener último cambio de un pedido
     */
    @Transactional(readOnly = true)
    public PedidoHistorial obtenerUltimoCambio(Integer pedidoId) {
        List<PedidoHistorial> historial = historialRepository.findTopByPedidoIdOrderByFechaCambioDesc(pedidoId);
        return historial.isEmpty() ? null : historial.get(0);
    }

    /**
     * ✅ Contar cambios de un pedido
     */
    @Transactional(readOnly = true)
    public Long contarCambios(Integer pedidoId) {
        return historialRepository.countByPedidoId(pedidoId);
    }

    /**
     * ✅ Método helper para extraer IP de request
     */
    public static String extraerIP(jakarta.servlet.http.HttpServletRequest request) {
        if (request == null) return "N/A";

        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        // Si hay múltiples IPs, tomar la primera
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }

        return ip != null ? ip : "N/A";
    }
}
