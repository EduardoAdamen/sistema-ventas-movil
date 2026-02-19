# 🟡 ALTO #004: Logging Estructurado en Pagos

## Problema
```java
// PagoServiceImpl.java - Sin logging de operaciones críticas
// No hay trazabilidad de:
// - Intentos de pago
// - Montos procesados
// - Tiempos de respuesta
// - Errores de pasarela
```

## Impacto
- Imposible auditar operaciones financieras
- Difícil depurar problemas de pago
- Riesgo legal en disputas con clientes
- Sin métricas de éxito/fallo

---

## Solución Completa

### 1. Agregar Dependencia para Logging Estructurado (Opcional)

```xml
<!-- pom.xml - Para logs en formato JSON (recomendado para producción) -->
<dependency>
    <groupId>net.logstash.logback</groupId>
    <artifactId>logstash-logback-encoder</artifactId>
    <version>7.4</version>
</dependency>
```

### 2. Crear PaymentLogger Especializado

```java
package com.eduardo.ecommerce.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
public class PaymentLogger {

    private static final Logger log = LoggerFactory.getLogger("PAYMENT_AUDIT");

    // ✅ Generar ID único para rastreo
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

    public void logPaymentAttempt(String metodoPago, String referencia) {
        log.info("PAYMENT_ATTEMPT | metodoPago={} | referencia={}",
            metodoPago, referencia);
    }

    public void logPaymentSuccess(String transactionId, Duration duracion) {
        log.info("PAYMENT_SUCCESS | transactionId={} | duracion_ms={}",
            transactionId, duracion.toMillis());
        clearContext();
    }

    public void logPaymentFailure(String transactionId, String errorCode, String errorMessage) {
        log.error("PAYMENT_FAILED | transactionId={} | errorCode={} | errorMessage={}",
            transactionId, errorCode, errorMessage);
        clearContext();
    }

    public void logPaymentTimeout(String transactionId, Duration timeout) {
        log.error("PAYMENT_TIMEOUT | transactionId={} | timeout_ms={}",
            transactionId, timeout.toMillis());
        clearContext();
    }

    public void logRefund(Integer pedidoId, BigDecimal monto, String motivo) {
        String refundId = UUID.randomUUID().toString();
        log.info("REFUND_INITIATED | pedidoId={} | monto={} | motivo={} | refundId={}",
            pedidoId, monto, motivo, refundId);
    }

    public void logPartialRefund(Integer pedidoId, BigDecimal montoOriginal, 
                                  BigDecimal montoReembolsado, String motivo) {
        log.info("PARTIAL_REFUND | pedidoId={} | montoOriginal={} | montoReembolsado={} | motivo={}",
            pedidoId, montoOriginal, montoReembolsado, motivo);
    }

    public void logSuspiciousActivity(Integer clienteId, String razon, String detalles) {
        log.warn("SUSPICIOUS_ACTIVITY | clienteId={} | razon={} | detalles={}",
            clienteId, razon, detalles);
    }

    private void clearContext() {
        MDC.clear();
    }
}
```

### 3. Integrar en PagoService

```java
package com.eduardo.ecommerce.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class PagoServiceImpl implements PagoService {

    private final PedidoRepository pedidoRepository;
    private final PaymentLogger paymentLogger;
    
    @Override
    @Transactional
    public PagoResultado procesarPago(Integer pedidoId, PagoRequestDto request) {
        Instant inicio = Instant.now();
        String transactionId = null;
        
        try {
            // 1. Obtener pedido
            Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));
            
            // 2. Iniciar logging de transacción
            transactionId = paymentLogger.startTransaction(
                pedidoId, 
                pedido.getCliente().getId(), 
                pedido.getTotal()
            );
            
            // 3. Validar monto
            validarMonto(pedido.getTotal(), request.getMonto());
            
            // 4. Log del intento
            paymentLogger.logPaymentAttempt(
                request.getMetodoPago(), 
                request.getReferencia()
            );
            
            // 5. Procesar con pasarela (simulado)
            ResultadoPasarela resultado = procesarConPasarela(request);
            
            // 6. Actualizar estado del pedido
            pedido.setEstado(EstadoPedido.PAGADO);
            pedido.setReferenciaPago(resultado.getReferencia());
            pedidoRepository.save(pedido);
            
            // 7. Log éxito
            Duration duracion = Duration.between(inicio, Instant.now());
            paymentLogger.logPaymentSuccess(transactionId, duracion);
            
            return PagoResultado.exitoso(transactionId, resultado.getReferencia());
            
        } catch (PaymentGatewayException e) {
            // Error de pasarela de pago
            paymentLogger.logPaymentFailure(transactionId, e.getErrorCode(), e.getMessage());
            throw e;
            
        } catch (PaymentTimeoutException e) {
            // Timeout
            paymentLogger.logPaymentTimeout(transactionId, e.getTimeout());
            throw e;
            
        } catch (Exception e) {
            // Error inesperado
            log.error("Error inesperado procesando pago", e);
            paymentLogger.logPaymentFailure(transactionId, "INTERNAL_ERROR", e.getMessage());
            throw new PaymentProcessingException("Error procesando pago", e);
        }
    }

    @Override
    @Transactional
    public void procesarReembolso(Integer pedidoId, BigDecimal monto, String motivo) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
            .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));
        
        if (monto.compareTo(pedido.getTotal()) == 0) {
            paymentLogger.logRefund(pedidoId, monto, motivo);
        } else {
            paymentLogger.logPartialRefund(pedidoId, pedido.getTotal(), monto, motivo);
        }
        
        // Lógica de reembolso...
        pedido.setEstado(EstadoPedido.REEMBOLSADO);
        pedidoRepository.save(pedido);
    }

    private void validarMonto(BigDecimal esperado, BigDecimal recibido) {
        if (esperado.compareTo(recibido) != 0) {
            throw new BadRequestException(
                String.format("Monto no coincide. Esperado: %s, Recibido: %s", 
                    esperado, recibido)
            );
        }
    }
}
```

### 4. Configurar Logback para Archivos de Auditoría

```xml
<!-- src/main/resources/logback-spring.xml -->
<?xml version="1.0" encoding="UTF-8"?>
<configuration>

    <!-- Console appender normal -->
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <!-- Archivo de auditoría de pagos -->
    <appender name="PAYMENT_AUDIT_FILE" 
              class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/payment-audit.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>logs/archived/payment-audit.%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>90</maxHistory> <!-- Retener 90 días -->
            <totalSizeCap>10GB</totalSizeCap>
        </rollingPolicy>
        <encoder>
            <!-- Formato estructurado para parsing -->
            <pattern>%d{ISO8601}|%X{transactionId}|%X{pedidoId}|%X{clienteId}|%X{monto}|%msg%n</pattern>
        </encoder>
    </appender>

    <!-- Logger específico para auditoría de pagos -->
    <logger name="PAYMENT_AUDIT" level="INFO" additivity="false">
        <appender-ref ref="PAYMENT_AUDIT_FILE"/>
        <appender-ref ref="CONSOLE"/>
    </logger>

    <!-- Root logger -->
    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
    </root>

</configuration>
```

### 5. Configuración para Producción (JSON)

```xml
<!-- logback-spring.xml - Versión JSON para ELK/Datadog -->
<appender name="PAYMENT_AUDIT_JSON" 
          class="ch.qos.logback.core.rolling.RollingFileAppender">
    <file>logs/payment-audit.json</file>
    <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
        <fileNamePattern>logs/archived/payment-audit.%d{yyyy-MM-dd}.json</fileNamePattern>
        <maxHistory>90</maxHistory>
    </rollingPolicy>
    <encoder class="net.logstash.logback.encoder.LogstashEncoder">
        <customFields>{"application":"ecommerce","type":"payment_audit"}</customFields>
        <includeMdcKeyName>transactionId</includeMdcKeyName>
        <includeMdcKeyName>pedidoId</includeMdcKeyName>
        <includeMdcKeyName>clienteId</includeMdcKeyName>
        <includeMdcKeyName>monto</includeMdcKeyName>
    </encoder>
</appender>
```

---

## Ejemplo de Logs Generados

### Formato Texto (Desarrollo)

```
2026-02-09 10:30:00.123|abc-123|456|789|150.00|PAYMENT_START | pedidoId=456 | clienteId=789 | monto=150.00 | transactionId=abc-123
2026-02-09 10:30:00.150|abc-123|456|789|150.00|PAYMENT_ATTEMPT | metodoPago=TARJETA | referencia=REF-789
2026-02-09 10:30:01.500|abc-123|456|789|150.00|PAYMENT_SUCCESS | transactionId=abc-123 | duracion_ms=1377
```

### Formato JSON (Producción)

```json
{
  "@timestamp": "2026-02-09T10:30:00.123Z",
  "level": "INFO",
  "logger_name": "PAYMENT_AUDIT",
  "message": "PAYMENT_START | pedidoId=456 | clienteId=789 | monto=150.00 | transactionId=abc-123",
  "transactionId": "abc-123",
  "pedidoId": "456",
  "clienteId": "789",
  "monto": "150.00",
  "application": "ecommerce",
  "type": "payment_audit"
}
```

---

## Queries de Análisis

```bash
# Buscar pagos fallidos en las últimas 24h
grep "PAYMENT_FAILED" logs/payment-audit.log | tail -100

# Contar pagos exitosos por día
grep "PAYMENT_SUCCESS" logs/payment-audit.log | cut -d'|' -f1 | cut -d' ' -f1 | sort | uniq -c

# Tiempo promedio de procesamiento
grep "PAYMENT_SUCCESS" logs/payment-audit.log | grep -oP 'duracion_ms=\K\d+' | awk '{sum+=$1; count++} END {print sum/count}'

# Actividad sospechosa
grep "SUSPICIOUS_ACTIVITY" logs/payment-audit.log
```

---

## Test de Validación

```java
@SpringBootTest
class PaymentLoggerTest {

    @Autowired
    private PaymentLogger paymentLogger;

    @Test
    void shouldLogPaymentTransaction() {
        // Act
        String txId = paymentLogger.startTransaction(123, 456, new BigDecimal("100.00"));
        paymentLogger.logPaymentAttempt("TARJETA", "REF-123");
        paymentLogger.logPaymentSuccess(txId, Duration.ofMillis(500));

        // Assert - Verificar en log file o usar ListAppender para tests
        assertThat(txId).isNotBlank();
    }
}
```

---

## Pasos de Implementación

1. [ ] Crear PaymentLogger.java
2. [ ] Crear logback-spring.xml con archivo de auditoría
3. [ ] Integrar PaymentLogger en PagoService
4. [ ] Configurar rotación y retención (90 días mínimo para compliance)
5. [ ] Agregar dependencia logstash-encoder para producción
6. [ ] Configurar alertas en monitoreo (pagos fallidos > umbral)
7. [ ] Documentar formato de logs para equipo de operaciones

---

## Estimación: 2 horas

**Desglose:**
- Crear PaymentLogger: 30 min
- Configurar logback: 30 min
- Integrar en PagoService: 30 min
- Tests: 20 min
- Documentación: 10 min

