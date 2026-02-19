package com.eduardo.ecommerce.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * ✅ ALTO-004 FIX: Logger especializado para operaciones de pago
 *
 * Proporciona logging estructurado para:
 * - Trazabilidad completa de pagos
 * - Auditoría de operaciones financieras
 * - Detección de actividad sospechosa
 * - Métricas de rendimiento
 */
@Component
public class PaymentLogger {

    private static final Logger log = LoggerFactory.getLogger("PAYMENT_AUDIT");

    /**
     * Inicia el logging de una transacción de pago
     * @param pedidoId ID del pedido
     * @param clienteId ID del cliente
     * @param monto Monto a procesar
     * @return ID único de transacción para rastreo
     */
    public String startTransaction(Integer pedidoId, Integer clienteId, BigDecimal monto) {
        String transactionId = UUID.randomUUID().toString();

        // MDC permite agregar contexto a todos los logs del thread
        MDC.put("transactionId", transactionId);
        MDC.put("pedidoId", String.valueOf(pedidoId));
        MDC.put("clienteId", String.valueOf(clienteId));
        MDC.put("monto", monto.toString());

        log.info("PAYMENT_START | pedidoId={} | clienteId={} | monto={} | transactionId={}",
            pedidoId, clienteId, monto, transactionId);

        return transactionId;
    }

    /**
     * Registra un intento de pago
     * @param metodoPago Método de pago utilizado
     * @param referencia Referencia externa (si aplica)
     */
    public void logPaymentAttempt(String metodoPago, String referencia) {
        log.info("PAYMENT_ATTEMPT | metodoPago={} | referencia={}",
            metodoPago, referencia != null ? referencia : "N/A");
    }

    /**
     * Registra un pago exitoso
     * @param transactionId ID de transacción
     * @param duracion Tiempo que tomó el proceso
     */
    public void logPaymentSuccess(String transactionId, Duration duracion) {
        log.info("PAYMENT_SUCCESS | transactionId={} | duracion_ms={}",
            transactionId, duracion.toMillis());
        clearContext();
    }

    /**
     * Registra un pago fallido
     * @param transactionId ID de transacción
     * @param errorCode Código de error
     * @param errorMessage Mensaje de error
     */
    public void logPaymentFailure(String transactionId, String errorCode, String errorMessage) {
        log.error("PAYMENT_FAILED | transactionId={} | errorCode={} | errorMessage={}",
            transactionId, errorCode, errorMessage);
        clearContext();
    }

    /**
     * Registra un timeout en el pago
     * @param transactionId ID de transacción
     * @param timeout Tiempo de timeout
     */
    public void logPaymentTimeout(String transactionId, Duration timeout) {
        log.error("PAYMENT_TIMEOUT | transactionId={} | timeout_ms={}",
            transactionId, timeout.toMillis());
        clearContext();
    }

    /**
     * Registra una simulación de pago (para el entorno actual)
     * @param transactionId ID de transacción
     * @param resultado Resultado de la simulación
     * @param duracion Duración del proceso
     */
    public void logPaymentSimulation(String transactionId, String resultado, Duration duracion) {
        if ("PAGADO".equals(resultado)) {
            log.info("PAYMENT_SIMULATION_SUCCESS | transactionId={} | resultado={} | duracion_ms={}",
                transactionId, resultado, duracion.toMillis());
        } else {
            log.warn("PAYMENT_SIMULATION_FAILED | transactionId={} | resultado={} | duracion_ms={}",
                transactionId, resultado, duracion.toMillis());
        }
        clearContext();
    }

    /**
     * Registra un reembolso
     * @param pedidoId ID del pedido
     * @param monto Monto del reembolso
     * @param motivo Motivo del reembolso
     */
    public void logRefund(Integer pedidoId, BigDecimal monto, String motivo) {
        String refundId = UUID.randomUUID().toString();
        log.info("REFUND_INITIATED | pedidoId={} | monto={} | motivo={} | refundId={}",
            pedidoId, monto, motivo, refundId);
    }

    /**
     * Registra un reembolso parcial
     */
    public void logPartialRefund(Integer pedidoId, BigDecimal montoOriginal,
                                  BigDecimal montoReembolsado, String motivo) {
        log.info("PARTIAL_REFUND | pedidoId={} | montoOriginal={} | montoReembolsado={} | motivo={}",
            pedidoId, montoOriginal, montoReembolsado, motivo);
    }

    /**
     * Registra actividad sospechosa
     * @param clienteId ID del cliente
     * @param razon Razón de la sospecha
     * @param detalles Detalles adicionales
     */
    public void logSuspiciousActivity(Integer clienteId, String razon, String detalles) {
        log.warn("SUSPICIOUS_ACTIVITY | clienteId={} | razon={} | detalles={}",
            clienteId, razon, detalles);
    }

    /**
     * Registra métricas de rendimiento de pagos
     * @param totalProcessed Total de pagos procesados
     * @param successRate Tasa de éxito
     * @param avgDuration Duración promedio
     */
    public void logPaymentMetrics(Integer totalProcessed, Double successRate, Duration avgDuration) {
        log.info("PAYMENT_METRICS | totalProcessed={} | successRate={}% | avgDuration_ms={}",
            totalProcessed, String.format("%.2f", successRate * 100), avgDuration.toMillis());
    }

    /**
     * Limpia el contexto MDC del thread actual
     */
    private void clearContext() {
        MDC.clear();
    }
}
