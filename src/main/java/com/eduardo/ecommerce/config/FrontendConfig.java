package com.eduardo.ecommerce.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * MEDIO-011 FIX: Externalización de URLs del Frontend
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "app.frontend")
public class FrontendConfig {

    private String baseUrl = "http://localhost:3000";
    private String resetPasswordPath = "/reset-password";
    private String verifyEmailPath = "/verify-email";
    private String orderConfirmationPath = "/orders";

    public String getResetPasswordUrl(String token) {
        return baseUrl + resetPasswordPath + "?token=" + token;
    }

    public String getVerifyEmailUrl(String token) {
        return baseUrl + verifyEmailPath + "?token=" + token;
    }

    public String getOrderUrl(Integer orderId) {
        return baseUrl + orderConfirmationPath + "/" + orderId;
    }
}
