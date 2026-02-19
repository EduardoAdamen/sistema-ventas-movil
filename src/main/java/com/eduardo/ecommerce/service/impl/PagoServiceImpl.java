package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.model.entity.Pedido;
import com.eduardo.ecommerce.service.IPagoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Random;

/**
 * ✅ ALTO-004 FIX: Servicio de pagos con logging estructurado completo
 *
 * Implementa trazabilidad completa de operaciones de pago para:
 * - Auditoría de transacciones financieras
 * - Detección de problemas y patrones
 * - Métricas de rendimiento
 * - Cumplimiento normativo
 */
@Service
public class PagoServiceImpl implements IPagoService {

    private static final Logger log = LoggerFactory.getLogger(PagoServiceImpl.class);
    private final Random random = new Random();
    private final PaymentLogger paymentLogger;
    private final PaymentMetricsService metricsService;

    public PagoServiceImpl(PaymentLogger paymentLogger, PaymentMetricsService metricsService) {
        this.paymentLogger = paymentLogger;
        this.metricsService = metricsService;
    }

    @Override
    public String procesarPago(Pedido pedido) {
        Instant inicio = Instant.now();
        String transactionId = null;

        try {
            // ✅ INICIO: Registrar inicio de transacción
            transactionId = paymentLogger.startTransaction(
                pedido.getId(),
                pedido.getCliente().getId(),
                pedido.getTotal()
            );

            // ✅ INTENTO: Registrar intento de pago
            paymentLogger.logPaymentAttempt("SIMULATION", "SIM-" + pedido.getId());

            // ✅ VALIDACIONES: Detectar actividad sospechosa
            validateSuspiciousActivity(pedido);

            // Simulación del procesamiento (en producción sería llamada a pasarela)
            String resultado = simularProcesamiento(pedido);

            Duration duracion = Duration.between(inicio, Instant.now());

            // ✅ MÉTRICAS: Registrar métricas según resultado
            if ("PAGADO".equals(resultado)) {
                metricsService.recordSuccessfulPayment(duracion, pedido.getTotal());
            } else {
                metricsService.recordFailedPayment(duracion);
            }

            // ✅ RESULTADO: Registrar resultado de la simulación
            paymentLogger.logPaymentSimulation(transactionId, resultado, duracion);

            // Log adicional en el logger estándar
            if ("PAGADO".equals(resultado)) {
                log.info("✅ Pago procesado exitosamente - Pedido #{} - Cliente #{} - Monto ${} - Duración: {}ms",
                    pedido.getId(), pedido.getCliente().getId(), pedido.getTotal(), duracion.toMillis());
            } else {
                log.warn("❌ Pago fallido - Pedido #{} - Cliente #{} - Monto ${} - Duración: {}ms",
                    pedido.getId(), pedido.getCliente().getId(), pedido.getTotal(), duracion.toMillis());
            }

            return resultado;

        } catch (Exception e) {
            // ✅ ERROR: Registrar errores inesperados
            Duration duracion = Duration.between(inicio, Instant.now());
            paymentLogger.logPaymentFailure(transactionId, "INTERNAL_ERROR", e.getMessage());
            metricsService.recordFailedPayment(duracion);

            log.error("💥 Error inesperado procesando pago - Pedido #{}", pedido.getId(), e);
            return "FALLIDO";
        }
    }

    /**
     * Simula el procesamiento de pago (reemplaza la lógica anterior)
     */
    private String simularProcesamiento(Pedido pedido) {
        // Simulación: 90% de éxito, 10% de fallo (para probar el manejo de errores)
        boolean exitoso = random.nextDouble() < 0.90;

        // Simular tiempo de procesamiento variable (50-500ms)
        try {
            Thread.sleep(50 + random.nextInt(450));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return exitoso ? "PAGADO" : "FALLIDO";
    }

    /**
     * ✅ SEGURIDAD: Validar actividad potencialmente sospechosa
     */
    private void validateSuspiciousActivity(Pedido pedido) {
        // Ejemplo: Montos muy altos podrían ser sospechosos
        if (pedido.getTotal().doubleValue() > 10000.00) {
            paymentLogger.logSuspiciousActivity(
                pedido.getCliente().getId(),
                "HIGH_AMOUNT",
                String.format("Monto inusualmente alto: $%.2f", pedido.getTotal())
            );
        }

        // Ejemplo: Pedidos en horarios extraños
        int hora = java.time.LocalTime.now().getHour();
        if (hora < 6 || hora > 23) {
            paymentLogger.logSuspiciousActivity(
                pedido.getCliente().getId(),
                "UNUSUAL_TIME",
                String.format("Pago procesado en horario inusual: %02d:00", hora)
            );
        }
    }
}