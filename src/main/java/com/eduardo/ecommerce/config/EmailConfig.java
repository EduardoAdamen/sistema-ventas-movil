package com.eduardo.ecommerce.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

/**
 * ✅ ALTO-010 FIX: Configuración de email con timeouts y resiliencia
 *
 * Configura JavaMailSender con timeouts específicos para evitar
 * bloqueos indefinidos en operaciones de email.
 */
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

    // ✅ ALTO-010 FIX: Timeouts configurables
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

        // Autenticación y seguridad
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.starttls.required", "true");
        props.put("mail.smtp.ssl.trust", host);

        // ✅ ALTO-010 FIX: Timeouts críticos para resiliencia
        props.put("mail.smtp.connectiontimeout", connectionTimeout);
        props.put("mail.smtp.timeout", readTimeout);
        props.put("mail.smtp.writetimeout", writeTimeout);

        // Configuración adicional para estabilidad
        props.put("mail.debug", "false");
        props.put("mail.transport.protocol", "smtp");

        return mailSender;
    }
}
