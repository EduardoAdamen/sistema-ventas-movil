package com.eduardo.ecommerce.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

/**
 * Configuración centralizada de límites de negocio
 * 
 * Propósito:
 * - Centralizar límites de montos y descuentos
 * - Eliminar magic numbers hardcoded en el código
 * - Permitir ajustes por entorno sin redeployment
 * - Validaciones consistentes en toda la aplicación
 *
 * @author Sistema de Seguridad Financiera
 * @since CRÍTICO-004-006 fix, MEDIO-003 enhancement
 */
@Slf4j
@Data
@Configuration
public class BusinessLimitsConfig {

    // ====================================================================
    // LÍMITES DEL CARRITO
    // ====================================================================

    @Value("${app.limits.carrito-max-items:50}")
    private Integer carritoMaxItems;

    @Value("${app.limits.carrito-max-cantidad-por-item:100}")
    private Integer carritoMaxCantidadPorItem;

    // ====================================================================
    // LÍMITES DE STOCK Y PRODUCTOS
    // ====================================================================

    @Value("${app.limits.producto-stock-minimo-threshold:10}")
    private Integer productoStockMinimoThreshold;

    @Value("${app.limits.producto-stock-maximo:999999}")
    private Integer productoStockMaximo;

    // ====================================================================
    // LÍMITES DE PAGINACIÓN
    // ====================================================================

    @Value("${app.limits.paginacion-default-size:20}")
    private Integer paginacionDefaultSize;

    @Value("${app.limits.paginacion-max-size:100}")
    private Integer paginacionMaxSize;

    // ====================================================================
    // LÍMITES DE ARCHIVOS
    // ====================================================================

    @Value("${app.limits.archivo-max-size-bytes:5242880}")  // 5MB
    private Long archivoMaxSizeBytes;

    @Value("${app.limits.archivo-extensiones-permitidas:jpg,jpeg,png,gif,webp}")
    private String archivoExtensionesPermitidas;

    // ====================================================================
    //  LÍMITES DE TOKENS Y SESIONES
    // ====================================================================

    @Value("${app.limits.password-reset-token-expiration-minutes:60}")
    private Integer passwordResetTokenExpirationMinutes;

    @Value("${app.limits.rate-limit-login-por-minuto:5}")
    private Integer rateLimitLoginPorMinuto;

    @Value("${app.limits.rate-limit-password-reset-por-hora:3}")
    private Integer rateLimitPasswordResetPorHora;

    // ====================================================================
    // LÍMITES DE PEDIDOS
    // ====================================================================

    @Value("${business.order.min-amount:10.00}")
    private BigDecimal orderMinAmount;

    @Value("${business.order.max-amount:50000.00}")
    private BigDecimal orderMaxAmount;

    @Value("${business.order.pos-max-amount:10000.00}")
    private BigDecimal posMaxAmount;

    // ====================================================================
    // LÍMITES DE DESCUENTOS
    // ====================================================================

    @Value("${business.discount.max-percentage:50.00}")
    private BigDecimal discountMaxPercentage;

    @Value("${business.pos.max-discount-percentage:30.00}")
    private BigDecimal posMaxDiscountPercentage;

    // ====================================================================
    // LÍMITES DE PRECIOS MANUALES POS
    // ====================================================================

    @Value("${business.pos.min-price-percentage:50.00}")
    private BigDecimal posMinPricePercentage;

    @Value("${business.pos.max-quantity:1000}")
    private Integer posMaxQuantity;

    // ====================================================================
    // VALIDACIONES NEGOCIO
    // ====================================================================

    /**
     * Valida que un monto esté dentro de los límites para pedidos online
     */
    public void validateOrderAmount(BigDecimal amount) {
        if (amount.compareTo(orderMinAmount) < 0) {
            throw new IllegalArgumentException(
                String.format("El pedido mínimo es $%.2f", orderMinAmount)
            );
        }

        if (amount.compareTo(orderMaxAmount) > 0) {
            throw new IllegalArgumentException(
                String.format("El pedido máximo es $%.2f. Contacte a ventas para pedidos mayoristas.", orderMaxAmount)
            );
        }
    }

    /**
     * Valida que un monto esté dentro de los límites para ventas POS
     */
    public void validatePosAmount(BigDecimal amount) {
        if (amount.compareTo(orderMinAmount) < 0) {
            throw new IllegalArgumentException(
                String.format("El pedido mínimo es $%.2f", orderMinAmount)
            );
        }

        if (amount.compareTo(posMaxAmount) > 0) {
            throw new IllegalArgumentException(
                String.format("El límite para ventas POS es $%.2f. Use el sistema de pedidos online para montos superiores.", posMaxAmount)
            );
        }
    }

    /**
     * Valida que un porcentaje de descuento esté dentro de los límites
     */
    public void validateDiscountPercentage(BigDecimal percentage, boolean isPosDiscount) {
        BigDecimal maxAllowed = isPosDiscount ? posMaxDiscountPercentage : discountMaxPercentage;

        if (percentage.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El descuento debe ser mayor a 0%");
        }

        if (percentage.compareTo(maxAllowed) > 0) {
            throw new IllegalArgumentException(
                String.format("El descuento máximo %s es %.2f%%",
                    isPosDiscount ? "en POS" : "permitido", maxAllowed)
            );
        }
    }

    /**
     * ✅ MEDIO-003 FIX: Valida límites del carrito
     */
    public void validateCarritoLimits(int itemsCount, int cantidad) {
        if (itemsCount > carritoMaxItems) {
            throw new IllegalArgumentException(
                String.format("El carrito no puede tener más de %d productos diferentes", carritoMaxItems)
            );
        }

        if (cantidad > carritoMaxCantidadPorItem) {
            throw new IllegalArgumentException(
                String.format("La cantidad máxima por producto es %d unidades", carritoMaxCantidadPorItem)
            );
        }
    }

    /**
     * ✅ MEDIO-003 FIX: Valida límites de paginación
     */
    public int validateAndGetPageSize(Integer requestedSize) {
        if (requestedSize == null) {
            return paginacionDefaultSize;
        }

        return Math.min(requestedSize, paginacionMaxSize);
    }

    /**
     * ✅ MEDIO-003 FIX: Valida si stock está bajo
     */
    public boolean isStockBajo(int stockActual) {
        return stockActual <= productoStockMinimoThreshold;
    }
    public void validateManualPrice(BigDecimal manualPrice, BigDecimal originalPrice) {
        if (manualPrice.compareTo(originalPrice) > 0) {
            throw new IllegalArgumentException("El precio manual no puede ser mayor al precio del producto");
        }

        // Calcular precio mínimo permitido (ej: 50% del precio original)
        BigDecimal minAllowed = originalPrice.multiply(posMinPricePercentage.divide(new BigDecimal("100")));

        if (manualPrice.compareTo(minAllowed) < 0) {
            throw new IllegalArgumentException(
                String.format("El precio manual no puede ser menor al %.0f%% del precio original ($%.2f)",
                    posMinPricePercentage, minAllowed)
            );
        }
    }

    /**
     * ✅ MEDIO-003 FIX: Log de configuración completa al arranque
     */
    public void logConfiguration() {
        log.info("💰 Configuración de límites de negocio:");

        // Límites financieros
        log.info("   📦 Pedido mínimo: $%.2f", orderMinAmount);
        log.info("   📦 Pedido máximo online: $%.2f", orderMaxAmount);
        log.info("   🏪 Pedido máximo POS: $%.2f", posMaxAmount);
        log.info("   🎫 Descuento máximo general: %.2f%%", discountMaxPercentage);
        log.info("   🎫 Descuento máximo POS: %.2f%%", posMaxDiscountPercentage);
        log.info("   💲 Precio mínimo POS: %.2f%% del precio original", posMinPricePercentage);

        // Nuevos límites del carrito
        log.info("   🛒 Carrito máximo productos: {} diferentes", carritoMaxItems);
        log.info("   🛒 Carrito máximo cantidad por producto: {} unidades", carritoMaxCantidadPorItem);

        // Límites de productos
        log.info("   📊 Stock mínimo threshold: {} unidades", productoStockMinimoThreshold);
        log.info("   📊 Stock máximo: {} unidades", productoStockMaximo);
        log.info("   📊 Cantidad máxima POS: {} unidades", posMaxQuantity);

        // Límites de paginación
        log.info("   📄 Paginación tamaño default: {}", paginacionDefaultSize);
        log.info("   📄 Paginación tamaño máximo: {}", paginacionMaxSize);

        // Límites de archivos
        log.info("   📁 Archivo tamaño máximo: {} bytes ({} MB)", archivoMaxSizeBytes, archivoMaxSizeBytes / 1024 / 1024);
        log.info("   📁 Extensiones permitidas: {}", archivoExtensionesPermitidas);

        // Límites de tokens y rate limiting
        log.info("   🔑 Password reset token expiración: {} minutos", passwordResetTokenExpirationMinutes);
        log.info("   🚦 Rate limit login: {}/minuto", rateLimitLoginPorMinuto);
        log.info("   🚦 Rate limit password reset: {}/hora", rateLimitPasswordResetPorHora);
    }
}
