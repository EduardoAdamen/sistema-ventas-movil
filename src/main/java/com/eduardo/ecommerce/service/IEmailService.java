package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.entity.Pedido;

public interface IEmailService {

    /**
     * Envía un correo de confirmación de pedido con una plantilla HTML.
     */
    void sendOrderConfirmationEmail(String toEmail, Pedido pedido);

    /**
     * Envía una notificación de cambio de estado del pedido.
     */
    void sendOrderStatusUpdateEmail(String toEmail, Pedido pedido, String nuevoEstado);

    /**
     * Envía un correo con el enlace para restablecer la contraseña.
     */
    void sendPasswordResetEmail(String toEmail, String resetUrl);
}
