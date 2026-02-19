# 🟡 ALTO #010: Falta Timeout en Operaciones de Email

## Problema
```properties
# application.properties
spring.mail.host=smtp.gmail.com
# ❌ Sin timeout configurado
# Si el servidor de email está lento, el request queda bloqueado indefinidamente
```

## Impacto
- Threads bloqueados indefinidamente
- Pool de conexiones agotado
- Timeouts en cascada
- Usuarios esperando sin respuesta

---

## Solución Completa

### 1. Agregar Configuración de Timeouts

```properties
# application.properties

# ==========================================
# CONFIGURACIÓN DE EMAIL
# ==========================================

spring.mail.host=${MAIL_HOST:smtp.gmail.com}
spring.mail.port=${MAIL_PORT:587}
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}

# ✅ TIMEOUTS (en milisegundos)
spring.mail.properties.mail.smtp.connectiontimeout=10000
spring.mail.properties.mail.smtp.timeout=10000
spring.mail.properties.mail.smtp.writetimeout=10000

# ✅ Configuración adicional
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.properties.mail.smtp.starttls.required=true

# ✅ Socket timeout para DNS
spring.mail.properties.mail.smtp.ssl.trust=smtp.gmail.com
```

### 2. Crear Configuración Dedicada de Email

```java
// EmailConfig.java
package com.eduardo.ecommerce.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
public class EmailConfig {

    @Value("${spring.mail.host}")
    private String host;

    @Value("${spring.mail.port}")
    private int port;

    @Value("${spring.mail.username}")
    private String username;

    @Value("${spring.mail.password}")
    private String password;

    // Timeouts configurables
    @Value("${app.mail.timeout.connection:10000}")
    private int connectionTimeout;

    @Value("${app.mail.timeout.read:10000}")
    private int readTimeout;

    @Value("${app.mail.timeout.write:10000}")
    private int writeTimeout;

    @Bean
    public JavaMailSender javaMailSender() {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);

        Properties props = mailSender.getJavaMailProperties();
        
        // Autenticación
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.starttls.required", "true");
        
        // ✅ TIMEOUTS - Crítico para resiliencia
        props.put("mail.smtp.connectiontimeout", connectionTimeout);
        props.put("mail.smtp.timeout", readTimeout);
        props.put("mail.smtp.writetimeout", writeTimeout);
        
        // Debug (solo desarrollo)
        props.put("mail.debug", "false");

        return mailSender;
    }
}
```

### 3. Implementar EmailService con Manejo de Errores

```java
// EmailServiceImpl.java
package com.eduardo.ecommerce.service.impl;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.mail.retry.max-attempts:3}")
    private int maxRetryAttempts;

    @Value("${app.mail.retry.delay-ms:2000}")
    private long retryDelayMs;

    @Override
    @Async("emailExecutor") // Usar executor dedicado
    public void sendOrderConfirmation(String to, String orderNumber, String content) {
        sendEmailWithRetry(to, "Confirmación de Pedido #" + orderNumber, content);
    }

    @Override
    @Async("emailExecutor")
    public void sendPasswordResetEmail(String to, String resetUrl) {
        String subject = "Restablecer Contraseña";
        String content = buildPasswordResetContent(resetUrl);
        sendEmailWithRetry(to, subject, content);
    }

    @Override
    @Async("emailExecutor")
    public void sendOrderStatusUpdateEmail(String to, String orderNumber, 
                                           String oldStatus, String newStatus) {
        String subject = "Actualización de Pedido #" + orderNumber;
        String content = buildStatusUpdateContent(orderNumber, oldStatus, newStatus);
        sendEmailWithRetry(to, subject, content);
    }

    /**
     * Envía email con reintentos automáticos
     */
    private void sendEmailWithRetry(String to, String subject, String htmlContent) {
        int attempts = 0;
        Exception lastException = null;

        while (attempts < maxRetryAttempts) {
            attempts++;
            Instant start = Instant.now();

            try {
                sendEmail(to, subject, htmlContent);
                
                Duration duration = Duration.between(start, Instant.now());
                log.info("Email enviado exitosamente | to={} | subject={} | attempt={} | duration_ms={}",
                    to, subject, attempts, duration.toMillis());
                return; // Éxito

            } catch (MailSendException e) {
                lastException = e;
                
                // Verificar si es timeout
                if (isTimeoutException(e)) {
                    log.warn("Timeout enviando email | to={} | attempt={}/{} | error={}",
                        to, attempts, maxRetryAttempts, e.getMessage());
                } else {
                    log.warn("Error enviando email | to={} | attempt={}/{} | error={}",
                        to, attempts, maxRetryAttempts, e.getMessage());
                }

                // Esperar antes de reintentar
                if (attempts < maxRetryAttempts) {
                    sleepBeforeRetry(retryDelayMs * attempts); // Backoff exponencial simple
                }
            }
        }

        // Todos los intentos fallaron
        log.error("Fallo definitivo enviando email después de {} intentos | to={} | subject={}",
            maxRetryAttempts, to, subject, lastException);
        
        // Opcionalmente: guardar en cola de fallidos para reintento manual
        saveToFailedEmailQueue(to, subject, htmlContent, lastException);
    }

    private void sendEmail(String to, String subject, String htmlContent) throws MailSendException {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true); // true = HTML

            mailSender.send(message);
            
        } catch (MessagingException e) {
            throw new MailSendException("Error creando mensaje de email", e);
        } catch (MailException e) {
            throw new MailSendException("Error enviando email", e);
        }
    }

    private boolean isTimeoutException(Exception e) {
        Throwable cause = e.getCause();
        while (cause != null) {
            if (cause instanceof SocketTimeoutException) {
                return true;
            }
            if (cause.getMessage() != null && 
                cause.getMessage().toLowerCase().contains("timeout")) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private void sleepBeforeRetry(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void saveToFailedEmailQueue(String to, String subject, 
                                        String content, Exception error) {
        // Implementar según necesidad:
        // - Guardar en tabla failed_emails
        // - Enviar a cola de mensajes (RabbitMQ, etc.)
        // - Notificar a admin
        log.error("TODO: Implementar cola de emails fallidos | to={}", to);
    }

    private String buildPasswordResetContent(String resetUrl) {
        return String.format("""
            <html>
            <body>
                <h2>Restablecer Contraseña</h2>
                <p>Has solicitado restablecer tu contraseña.</p>
                <p>Haz clic en el siguiente enlace:</p>
                <a href="%s">Restablecer Contraseña</a>
                <p>Este enlace expirará en 1 hora.</p>
                <p>Si no solicitaste esto, ignora este email.</p>
            </body>
            </html>
            """, resetUrl);
    }

    private String buildStatusUpdateContent(String orderNumber, 
                                            String oldStatus, String newStatus) {
        return String.format("""
            <html>
            <body>
                <h2>Actualización de Pedido</h2>
                <p>Tu pedido <strong>#%s</strong> ha sido actualizado.</p>
                <p>Estado anterior: %s</p>
                <p>Nuevo estado: <strong>%s</strong></p>
            </body>
            </html>
            """, orderNumber, oldStatus, newStatus);
    }
}
```

### 4. Configurar Executor Dedicado para Emails

```java
// AsyncConfig.java (agregar o actualizar)
package com.eduardo.ecommerce.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "emailExecutor")
    public Executor emailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        
        // ✅ Pool dedicado para emails
        executor.setCorePoolSize(2);      // 2 threads mínimo
        executor.setMaxPoolSize(5);       // 5 threads máximo
        executor.setQueueCapacity(100);   // Cola de 100 emails
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("email-");
        
        // ✅ Política cuando la cola está llena
        executor.setRejectedExecutionHandler((r, e) -> {
            // Log y guardar para reintento posterior
            System.err.println("Cola de emails llena, email rechazado");
        });
        
        executor.initialize();
        return executor;
    }
}
```

### 5. Agregar Propiedades Configurables

```properties
# application.properties

# ==========================================
# CONFIGURACIÓN DE REINTENTOS DE EMAIL
# ==========================================

# Máximo de reintentos
app.mail.retry.max-attempts=3

# Delay entre reintentos (ms)
app.mail.retry.delay-ms=2000

# Timeouts personalizados (ms)
app.mail.timeout.connection=10000
app.mail.timeout.read=10000
app.mail.timeout.write=10000
```

---

## Test de Validación

```java
@SpringBootTest
class EmailServiceTimeoutTest {

    @Autowired
    private EmailService emailService;

    @MockBean
    private JavaMailSender mailSender;

    @Test
    void sendEmail_DebeReintentarEnTimeout() {
        // Simular timeout en primeros 2 intentos, éxito en el 3ro
        AtomicInteger attempts = new AtomicInteger(0);
        
        doAnswer(invocation -> {
            if (attempts.incrementAndGet() < 3) {
                throw new MailSendException("Connection timeout", 
                    new SocketTimeoutException("connect timed out"));
            }
            return null;
        }).when(mailSender).send(any(MimeMessage.class));

        // Act
        emailService.sendOrderConfirmation("test@test.com", "123", "content");

        // Assert - Debe haber intentado 3 veces
        verify(mailSender, times(3)).send(any(MimeMessage.class));
    }

    @Test
    void sendEmail_DebeLoggearTimeout() {
        doThrow(new MailSendException("Timeout", 
            new SocketTimeoutException("Read timed out")))
            .when(mailSender).send(any(MimeMessage.class));

        emailService.sendPasswordResetEmail("test@test.com", "http://reset");

        // Verificar en logs que se registró el timeout
        // (usar ListAppender para verificar logs en tests)
    }
}
```

---

## Pasos de Implementación

1. [ ] Agregar timeouts en application.properties
2. [ ] Crear o actualizar EmailConfig.java
3. [ ] Modificar EmailServiceImpl con reintentos
4. [ ] Configurar Executor dedicado para emails
5. [ ] Agregar logging estructurado de emails
6. [ ] Tests de timeout
7. [ ] Opcional: Crear tabla failed_emails para reintentos manuales

---

## Estimación: 1 hora

**Desglose:**
- Configuración de timeouts: 15 min
- EmailServiceImpl con reintentos: 25 min
- AsyncConfig: 10 min
- Tests: 10 min

