package com.eduardo.ecommerce.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * ✅ ALTO-004 FIX: Servicio para recopilar y reportar métricas de pagos
 *
 * Recopila estadísticas en tiempo real de:
 * - Número de pagos procesados
 * - Tasa de éxito/fallo
 * - Tiempos de respuesta promedio
 * - Detección de anomalías
 */
@Service
public class PaymentMetricsService {

    private static final Logger log = LoggerFactory.getLogger(PaymentMetricsService.class);
    private final PaymentLogger paymentLogger;

    // Métricas en memoria (en producción usar Redis/Micrometer)
    private final AtomicInteger totalPayments = new AtomicInteger(0);
    private final AtomicInteger successfulPayments = new AtomicInteger(0);
    private final AtomicInteger failedPayments = new AtomicInteger(0);
    private final AtomicLong totalProcessingTime = new AtomicLong(0);
    private final ConcurrentHashMap<String, Integer> paymentsByHour = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, BigDecimal> amountsByHour = new ConcurrentHashMap<>();

    public PaymentMetricsService(PaymentLogger paymentLogger) {
        this.paymentLogger = paymentLogger;
    }

    /**
     * Registra una métrica de pago exitoso
     */
    public void recordSuccessfulPayment(Duration processingTime, BigDecimal amount) {
        totalPayments.incrementAndGet();
        successfulPayments.incrementAndGet();
        totalProcessingTime.addAndGet(processingTime.toMillis());

        String hour = getCurrentHour();
        paymentsByHour.merge(hour, 1, Integer::sum);
        amountsByHour.merge(hour, amount, BigDecimal::add);
    }

    /**
     * Registra una métrica de pago fallido
     */
    public void recordFailedPayment(Duration processingTime) {
        totalPayments.incrementAndGet();
        failedPayments.incrementAndGet();
        totalProcessingTime.addAndGet(processingTime.toMillis());

        String hour = getCurrentHour();
        paymentsByHour.merge(hour, 1, Integer::sum);
    }

    /**
     * Obtiene la tasa de éxito actual
     */
    public double getSuccessRate() {
        int total = totalPayments.get();
        return total > 0 ? (double) successfulPayments.get() / total : 0.0;
    }

    /**
     * Obtiene el tiempo promedio de procesamiento
     */
    public Duration getAverageProcessingTime() {
        int total = totalPayments.get();
        return total > 0 ? Duration.ofMillis(totalProcessingTime.get() / total) : Duration.ZERO;
    }

    /**
     * Reporta métricas cada 30 minutos
     */
    @Scheduled(fixedRate = 1800000) // 30 minutos
    public void reportHourlyMetrics() {
        int total = totalPayments.get();
        if (total > 0) {
            double successRate = getSuccessRate();
            Duration avgProcessingTime = getAverageProcessingTime();

            log.info("📊 PAYMENT_METRICS_REPORT | total={} | successful={} | failed={} | successRate={}% | avgTime={}ms",
                total, successfulPayments.get(), failedPayments.get(),
                String.format("%.2f", successRate * 100), avgProcessingTime.toMillis());

            // Log usando PaymentLogger para auditoría
            paymentLogger.logPaymentMetrics(total, successRate, avgProcessingTime);

            // Detectar anomalías
            detectAnomalies(successRate, avgProcessingTime);
        }
    }

    /**
     * Detecta anomalías en los pagos
     */
    private void detectAnomalies(double successRate, Duration avgProcessingTime) {
        // Tasa de éxito muy baja
        if (successRate < 0.8 && totalPayments.get() > 10) {
            log.warn("🚨 PAYMENT_ANOMALY | type=LOW_SUCCESS_RATE | rate={}% | threshold=80%",
                String.format("%.2f", successRate * 100));
        }

        // Tiempo de procesamiento muy alto
        if (avgProcessingTime.toMillis() > 5000 && totalPayments.get() > 5) {
            log.warn("🚨 PAYMENT_ANOMALY | type=HIGH_PROCESSING_TIME | time={}ms | threshold=5000ms",
                avgProcessingTime.toMillis());
        }

        // Verificar picos de actividad por hora
        String currentHour = getCurrentHour();
        Integer paymentsThisHour = paymentsByHour.get(currentHour);
        if (paymentsThisHour != null && paymentsThisHour > 100) {
            log.info("📈 PAYMENT_SPIKE | hour={} | payments={}", currentHour, paymentsThisHour);
        }
    }

    /**
     * Obtiene la hora actual en formato HH para agrupación
     */
    private String getCurrentHour() {
        return String.format("%02d", LocalDateTime.now().getHour());
    }

    /**
     * Reinicia las métricas (para testing o inicio de día)
     */
    public void resetMetrics() {
        totalPayments.set(0);
        successfulPayments.set(0);
        failedPayments.set(0);
        totalProcessingTime.set(0);
        paymentsByHour.clear();
        amountsByHour.clear();

        log.info("🔄 Payment metrics reset");
    }

    /**
     * Obtiene un resumen actual de métricas
     */
    public PaymentMetricsSummary getCurrentMetrics() {
        return new PaymentMetricsSummary(
            totalPayments.get(),
            successfulPayments.get(),
            failedPayments.get(),
            getSuccessRate(),
            getAverageProcessingTime()
        );
    }

    /**
     * Clase para encapsular métricas
     */
    public static class PaymentMetricsSummary {
        public final int totalPayments;
        public final int successfulPayments;
        public final int failedPayments;
        public final double successRate;
        public final Duration averageProcessingTime;

        public PaymentMetricsSummary(int totalPayments, int successfulPayments,
                                   int failedPayments, double successRate,
                                   Duration averageProcessingTime) {
            this.totalPayments = totalPayments;
            this.successfulPayments = successfulPayments;
            this.failedPayments = failedPayments;
            this.successRate = successRate;
            this.averageProcessingTime = averageProcessingTime;
        }

        @Override
        public String toString() {
            return String.format("PaymentMetrics{total=%d, success=%d, failed=%d, rate=%.2f%%, avgTime=%dms}",
                totalPayments, successfulPayments, failedPayments, successRate * 100, averageProcessingTime.toMillis());
        }
    }
}
