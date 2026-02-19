package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.model.entity.Pedido;
import com.eduardo.ecommerce.service.IEmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.Instant;

/**
 * ✅ ALTO-010 FIX: EmailService con manejo de timeouts y reintentos automáticos
 */
@Service
public class EmailServiceImpl implements IEmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${mail.from}")
    private String fromEmail;

    // ✅ ALTO-010 FIX: Configuración de reintentos
    @Value("${app.mail.retry.max-attempts:3}")
    private int maxRetryAttempts;

    @Value("${app.mail.retry.delay-ms:2000}")
    private long retryDelayMs;

    public EmailServiceImpl(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    // ✅ ALTO-009 FIX: Usar executor dedicado para emails
    @Async("emailExecutor")
    @Override
    public void sendOrderConfirmationEmail(String toEmail, Pedido pedido) {
        Context context = new Context();
        context.setVariable("pedido", pedido);
        context.setVariable("clienteNombre", pedido.getCliente().getNombre());

        String htmlContent = templateEngine.process("order-confirmation", context);
        String subject = "✅ Pedido #" + pedido.getId() + " Confirmado";

        // ✅ ALTO-010 FIX: Enviar con reintentos automáticos
        sendEmailWithRetry(toEmail, subject, htmlContent, "ORDER_CONFIRMATION", pedido.getId());
    }

    // ✅ ALTO-009 FIX: Usar executor dedicado para emails
    @Async("emailExecutor")
    @Override
    public void sendOrderStatusUpdateEmail(String toEmail, Pedido pedido, String nuevoEstado) {
        Context context = new Context();
        context.setVariable("pedido", pedido);
        context.setVariable("nuevoEstado", nuevoEstado);

        String htmlContent = templateEngine.process("order-status-update", context);
        String subject = "🚚 Tu pedido #" + pedido.getId() + " ha sido actualizado a: " + nuevoEstado;

        // ✅ ALTO-010 FIX: Enviar con reintentos automáticos
        sendEmailWithRetry(toEmail, subject, htmlContent, "STATUS_UPDATE", pedido.getId());
    }

    // ✅ MEDIO-011 FIX: Implementación de envío de email de reset password
    @Async("emailExecutor")
    @Override
    public void sendPasswordResetEmail(String toEmail, String resetUrl) {
        logger.info("Iniciando envío de correo de recuperación de contraseña a: {}", toEmail);

        try {
            Context context = new Context();
            context.setVariable("resetUrl", resetUrl);
            // Si tuvieramos template HTML, usaríamos context aquí

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Restablecimiento de Contraseña - E-commerce");

            // Usamos un template simple inline o podríamos cargar uno thymeleaf si existiera "email/reset-password"
            // Por ahora usamos texto simple/html básico para cumplir con el requerimiento
            String htmlContent = String.format(
                "<html><body>" +
                "<h2>Solicitud de restablecimiento de contraseña</h2>" +
                "<p>Has solicitado restablecer tu contraseña. Haz clic en el siguiente enlace:</p>" +
                "<p><a href='%s'>Restablecer Contraseña</a></p>" +
                "<p>Si no solicitaste esto, ignora este mensaje.</p>" +
                "</body></html>",
                resetUrl
            );

            helper.setText(htmlContent, true);

            logger.info("Enviando correo de reset a {}...", toEmail);
            mailSender.send(message);
            logger.info("Correo de reset enviado exitosamente a {}", toEmail);

        } catch (MessagingException | MailException e) {
            logger.error("Error al enviar correo de reset a {}: {}", toEmail, e.getMessage());
            // Aquí podríamos implementar lógica de reintento similar a los otros métodos si fuera necesario
        }
    }

    /**
     * ✅ ALTO-010 FIX: Método principal con reintentos automáticos y manejo de timeouts
     */
    private void sendEmailWithRetry(String to, String subject, String htmlContent, String emailType, Object referenceId) {
        int attempts = 0;
        Exception lastException = null;

        while (attempts < maxRetryAttempts) {
            attempts++;
            Instant start = Instant.now();

            try {
                sendEmail(to, subject, htmlContent);

                Duration duration = Duration.between(start, Instant.now());
                logger.info("📧 Email enviado exitosamente | type={} | to={} | subject={} | attempt={} | duration_ms={} | ref={}",
                    emailType, to, subject, attempts, duration.toMillis(), referenceId);
                return; // ✅ Éxito

            } catch (MailSendException e) {
                lastException = e;
                Duration duration = Duration.between(start, Instant.now());

                // ✅ Verificar si es timeout específicamente
                if (isTimeoutException(e)) {
                    logger.warn("⏱️ Timeout enviando email | type={} | to={} | attempt={}/{} | duration_ms={} | ref={} | error={}",
                        emailType, to, attempts, maxRetryAttempts, duration.toMillis(), referenceId, e.getMessage());
                } else {
                    logger.warn("⚠️ Error enviando email | type={} | to={} | attempt={}/{} | duration_ms={} | ref={} | error={}",
                        emailType, to, attempts, maxRetryAttempts, duration.toMillis(), referenceId, e.getMessage());
                }

                // ✅ Esperar antes de reintentar (backoff exponencial simple)
                if (attempts < maxRetryAttempts) {
                    sleepBeforeRetry(retryDelayMs * attempts);
                }
            }
        }

        // ❌ Todos los intentos fallaron
        logger.error("💥 FALLO DEFINITIVO enviando email después de {} intentos | type={} | to={} | subject={} | ref={}",
            maxRetryAttempts, emailType, to, subject, referenceId, lastException);

        // ✅ Guardar en cola de fallidos para reintento manual
        saveToFailedEmailQueue(to, subject, htmlContent, emailType, referenceId, lastException);
    }

    /**
     * ✅ ALTO-010 FIX: Método básico de envío con manejo de errores específico
     */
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

    /**
     * ✅ ALTO-010 FIX: Detectar si la excepción fue causada por timeout
     */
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

    /**
     * ✅ ALTO-010 FIX: Espera con manejo de interrupción
     */
    private void sleepBeforeRetry(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warn("🔄 Reintento de email interrumpido");
        }
    }

    /**
     * ✅ ALTO-010 FIX: Guardar emails fallidos para reintento manual posterior
     */
    private void saveToFailedEmailQueue(String to, String subject, String content,
                                        String emailType, Object referenceId, Exception error) {
        // TODO: Implementar según necesidades del proyecto:
        // - Guardar en tabla failed_emails con timestamp
        // - Enviar a cola de mensajes (RabbitMQ, SQS, etc.)
        // - Notificar a administradores por Slack/Teams
        // - Crear métricas de fallos de email

        logger.error("🚨 TODO: Implementar cola de emails fallidos | type={} | to={} | ref={} | subject='{}'",
                    emailType, to, referenceId, subject);

        // Por ahora, log estructurado para monitoreo
        logger.error("FAILED_EMAIL_QUEUE | type={} | to={} | subject={} | ref={} | error_type={} | error_msg={}",
                    emailType, to, subject, referenceId, error.getClass().getSimpleName(), error.getMessage());
    }
}

