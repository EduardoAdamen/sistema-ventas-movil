-- =================================================================================================
-- SCRIPT COMPLETO DE BASE DE DATOS - E-COMMERCE OMNICANAL (V5.1 - CONSOLIDADO)
-- Incluye: POS, Facturación MX, Categoría Única (1:N), Borrado Lógico, Auditoría y Performance
-- Requiere: MySQL 8.0+
-- =================================================================================================

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
SET NAMES utf8mb4;
SET sql_mode = 'STRICT_ALL_TABLES,NO_ENGINE_SUBSTITUTION';

-- -----------------------------------------------------------
-- 1. LIMPIEZA (DROP TABLES EN ORDEN INVERSO PARA EVITAR ERRORES DE FK)
-- -----------------------------------------------------------
DROP TABLE IF EXISTS `detalles_orden_de_compra`;
DROP TABLE IF EXISTS `ordenes_de_compra`;
DROP TABLE IF EXISTS `proveedores`;
DROP TABLE IF EXISTS `pedidos_historial`;
DROP TABLE IF EXISTS `cliente_pos_categorias`;
DROP TABLE IF EXISTS `password_reset_tokens`;
DROP TABLE IF EXISTS `usuarios_roles`;
DROP TABLE IF EXISTS `notification_state`;
DROP TABLE IF EXISTS `roles`;
DROP TABLE IF EXISTS `usuarios`;
DROP TABLE IF EXISTS `detalles_pedido`;
DROP TABLE IF EXISTS `pedidos`;
DROP TABLE IF EXISTS `reseñas`;
DROP TABLE IF EXISTS `items_carrito`;
DROP TABLE IF EXISTS `carritos`;
DROP TABLE IF EXISTS `productos`;
DROP TABLE IF EXISTS `marcas`;
DROP TABLE IF EXISTS `categorias`;
DROP TABLE IF EXISTS `clientes_pos_info`;
DROP TABLE IF EXISTS `categorias_cliente`;
DROP TABLE IF EXISTS `direcciones`;
DROP TABLE IF EXISTS `clientes`;
DROP TABLE IF EXISTS `codigos_descuento`;

-- -----------------------------------------------------------
-- 2. SEGURIDAD Y USUARIOS
-- -----------------------------------------------------------

CREATE TABLE `roles` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(50) NOT NULL UNIQUE,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `usuarios` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `email` VARCHAR(100) NOT NULL UNIQUE,
    `password` VARCHAR(255) NOT NULL,
    `enabled` BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (`id`),
    INDEX `idx_usuarios_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `notification_state` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `usuario_id` INT NULL COMMENT 'FK opcional hacia usuarios.id',
    `username` VARCHAR(150) NOT NULL COMMENT 'Email del principal',
    `last_checked_clientes` TIMESTAMP NULL,
    `last_checked_pedidos_online` TIMESTAMP NULL,
    `last_checked_pedidos_pos` TIMESTAMP NULL,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_notification_state_username` (`username`),
    CONSTRAINT `fk_notification_state_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `usuarios_roles` (
    `usuario_id` INT NOT NULL,
    `rol_id` INT NOT NULL,
    PRIMARY KEY (`usuario_id`, `rol_id`),
    CONSTRAINT `fk_usuarios_roles_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios`(`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_usuarios_roles_rol` FOREIGN KEY (`rol_id`) REFERENCES `roles`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `password_reset_tokens` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `token` VARCHAR(255) NOT NULL UNIQUE,
    `usuario_id` INT NOT NULL,
    `expiry_date` DATETIME NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_password_reset_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------
-- 3. CATÁLOGO DE PRODUCTOS
-- -----------------------------------------------------------

CREATE TABLE `categorias` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(100) NOT NULL UNIQUE,
    `descripcion` TEXT,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `marcas` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(100) NOT NULL UNIQUE,
    `descripcion` TEXT,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `productos` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(255) NOT NULL,
    `descripcion` TEXT NOT NULL,
    `precio` DECIMAL(10,2) NOT NULL,
    `stock` INT NOT NULL COMMENT 'Stock disponible. Debe ser >= 0 y <= 999,999.',
    `imagen_url` VARCHAR(255),
    `categoria_id` INT,
    `marca_id` INT,
    `proveedor_id` INT,
    `version` BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_productos_categoria` FOREIGN KEY (`categoria_id`) REFERENCES `categorias`(`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_productos_marca` FOREIGN KEY (`marca_id`) REFERENCES `marcas`(`id`) ON DELETE SET NULL,
    CONSTRAINT `check_stock_no_negativo` CHECK (`stock` >= 0),
    CONSTRAINT `check_stock_limite_maximo` CHECK (`stock` <= 999999),
    CONSTRAINT `check_precio_positivo` CHECK (`precio` > 0.00),
    FULLTEXT INDEX `idx_productos_busqueda` (`nombre`, `descripcion`),
    INDEX `idx_productos_stock_opt` (`stock`),
    INDEX `idx_productos_categoria` (`categoria_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------
-- 4. CLIENTES BASE
-- -----------------------------------------------------------

CREATE TABLE `clientes` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(100) NOT NULL,
    `apellido` VARCHAR(100) NOT NULL,
    `telefono` VARCHAR(20),
    `usuario_id` INT NULL,
    `fecha_registro` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `registration_channel` VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    `activo` BOOLEAN NOT NULL DEFAULT TRUE,
    `creado_por` VARCHAR(100) DEFAULT NULL,
    `actualizado_por` VARCHAR(100) DEFAULT NULL,
    `fecha_actualizacion` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_clientes_usuario` FOREIGN KEY (`usuario_id`) REFERENCES `usuarios`(`id`) ON DELETE CASCADE,
    INDEX `idx_clientes_nombre_apellido` (`nombre`, `apellido`),
    INDEX `idx_clientes_telefono` (`telefono`),
    INDEX `idx_clientes_activo` (`activo`),
    INDEX `idx_clientes_usuario` (`usuario_id`),
    INDEX `idx_clientes_canal` (`registration_channel`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `direcciones` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `calle` VARCHAR(255) NOT NULL,
    `ciudad` VARCHAR(100) NOT NULL,
    `codigo_postal` VARCHAR(10) NOT NULL,
    `pais` VARCHAR(100) NOT NULL,
    `cliente_id` INT NOT NULL,
    `es_predeterminada` TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_direcciones_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `clientes`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------
-- 5. CATEGORÍAS DE CLIENTES (Catálogo)
-- -----------------------------------------------------------

CREATE TABLE `categorias_cliente` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `nombre` VARCHAR(50) NOT NULL UNIQUE,
    `clave` VARCHAR(20) NOT NULL UNIQUE,
    `color` VARCHAR(20) DEFAULT '#808080',
    `descripcion` TEXT,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------
-- 6. CLIENTES POS INFO (Con Relación 1:N a Categoría)
-- -----------------------------------------------------------

CREATE TABLE `clientes_pos_info` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `cliente_id` INT NOT NULL UNIQUE,
    `categoria_id` INT NULL,
    `rfc` VARCHAR(13),
    `razon_social` VARCHAR(200),
    `regimen_fiscal` VARCHAR(5) COMMENT 'Ej: 601, 626',
    `codigo_postal` VARCHAR(5) COMMENT 'CP Fiscal',
    `direccion_fiscal` TEXT,
    `uso_cfdi` VARCHAR(5) COMMENT 'Ej: G03, S01',
    `email_facturacion` VARCHAR(150),
    `notas` TEXT,
    `vendedor_asignado` VARCHAR(100),
    `es_frecuente` BOOLEAN DEFAULT FALSE,
    `descuento_preferencial` DECIMAL(5,2) DEFAULT 0.00,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_clientes_pos_info_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `clientes`(`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_clientes_pos_categoria` FOREIGN KEY (`categoria_id`) REFERENCES `categorias_cliente`(`id`) ON DELETE SET NULL,
    INDEX `idx_clientes_pos_rfc` (`rfc`),
    INDEX `idx_clientes_pos_razon` (`razon_social`),
    INDEX `idx_clientes_pos_frecuente` (`es_frecuente`),
    INDEX `idx_clientes_pos_categoria` (`categoria_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------
-- 7. INTERACCIÓN Y CARRITO
-- -----------------------------------------------------------

CREATE TABLE `carritos` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `cliente_id` INT NOT NULL UNIQUE,
    `fecha_creacion` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `fecha_actualizacion` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_carritos_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `clientes`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `items_carrito` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `cantidad` INT NOT NULL,
    `carrito_id` INT NOT NULL,
    `producto_id` INT NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_items_carrito_carrito` FOREIGN KEY (`carrito_id`) REFERENCES `carritos`(`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_items_carrito_producto` FOREIGN KEY (`producto_id`) REFERENCES `productos`(`id`) ON DELETE CASCADE,
    UNIQUE KEY `ux_items_carrito_carrito_producto` (`carrito_id`, `producto_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `resenias` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `comentario` TEXT,
    `calificacion` INT NOT NULL,
    `fecha` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `cliente_id` INT NOT NULL,
    `producto_id` INT NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `chk_reseñas_calificacion` CHECK (`calificacion` BETWEEN 1 AND 5),
    CONSTRAINT `fk_reseñas_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `clientes`(`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_reseñas_producto` FOREIGN KEY (`producto_id`) REFERENCES `productos`(`id`) ON DELETE CASCADE,
    UNIQUE KEY `ux_reseñas_cliente_producto` (`cliente_id`, `producto_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------
-- 8. PEDIDOS
-- -----------------------------------------------------------

CREATE TABLE `pedidos` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `fecha_creacion` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `estado` VARCHAR(50) NOT NULL,
    `channel` VARCHAR(10) NOT NULL DEFAULT 'ONLINE',
    `total` DECIMAL(10,2) NOT NULL,
    `cliente_id` INT NOT NULL,
    `direccion_id` INT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_pedidos_cliente` FOREIGN KEY (`cliente_id`) REFERENCES `clientes`(`id`) ON DELETE RESTRICT,
    CONSTRAINT `fk_pedidos_direccion` FOREIGN KEY (`direccion_id`) REFERENCES `direcciones`(`id`) ON DELETE RESTRICT,
    INDEX `idx_pedidos_estado` (`estado`),
    INDEX `idx_pedidos_fecha` (`fecha_creacion`),
    INDEX `idx_pedidos_fecha_creacion` (`fecha_creacion` DESC),
    INDEX `idx_pedidos_cliente_fecha` (`cliente_id`, `fecha_creacion` DESC),
    INDEX `idx_pedidos_estado_fecha` (`estado`, `fecha_creacion` DESC),
    INDEX `idx_pedidos_canal_fecha` (`channel`, `fecha_creacion` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `detalles_pedido` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `cantidad` INT NOT NULL,
    `precio_unitario` DECIMAL(10,2) NOT NULL,
    `subtotal` DECIMAL(10,2) NOT NULL,
    `pedido_id` INT NOT NULL,
    `producto_id` INT NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_detalles_pedido_pedido` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos`(`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_detalles_pedido_producto` FOREIGN KEY (`producto_id`) REFERENCES `productos`(`id`) ON DELETE RESTRICT,
    INDEX `idx_detalle_pedidos_producto` (`producto_id`),
    INDEX `idx_detalle_pedidos_pedido` (`pedido_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `codigos_descuento` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `codigo` VARCHAR(50) NOT NULL UNIQUE,
    `porcentaje_descuento` DECIMAL(5,2) NOT NULL,
    `fecha_expiracion` DATE,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------
-- 8.5. AUDITORÍA DE PEDIDOS
-- -----------------------------------------------------------

CREATE TABLE `pedidos_historial` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `pedido_id` INT NOT NULL,
    `estado_anterior` VARCHAR(50) COMMENT 'Estado antes del cambio',
    `estado_nuevo` VARCHAR(50) NOT NULL COMMENT 'Estado después del cambio',
    `fecha_cambio` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Timestamp del cambio',
    `usuario_cambio` VARCHAR(100) COMMENT 'Usuario que realizó el cambio',
    `ip_origen` VARCHAR(50) COMMENT 'IP desde donde se realizó el cambio',
    `notas` TEXT COMMENT 'Notas adicionales del cambio',
    `tipo_cambio` VARCHAR(30) DEFAULT 'ESTADO' COMMENT 'Tipo: ESTADO, PAGO, CANCELACION, etc',
    CONSTRAINT `fk_historial_pedido` FOREIGN KEY (`pedido_id`) REFERENCES `pedidos`(`id`) ON DELETE CASCADE,
    INDEX `idx_historial_pedido` (`pedido_id`),
    INDEX `idx_historial_fecha` (`fecha_cambio`),
    INDEX `idx_historial_usuario` (`usuario_cambio`),
    INDEX `idx_historial_estado` (`estado_nuevo`),
    INDEX `idx_historial_tipo` (`tipo_cambio`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT = 'Tabla de auditoría para cambios de estado y modificaciones de pedidos';

-- -----------------------------------------------------------
-- 8.6. PROVEEDORES Y COMPRAS
-- -----------------------------------------------------------

CREATE TABLE `proveedores` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `nombre` VARCHAR(200) NOT NULL,
    `contacto_principal` VARCHAR(100),
    `email_contacto` VARCHAR(100),
    `telefono_contacto` VARCHAR(50),
    `direccion` TEXT,
    `rfc` VARCHAR(13),
    `fecha_registro` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `notas` TEXT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `ordenes_de_compra` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `proveedor_id` INT NOT NULL,
    `fecha_creacion` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `fecha_recepcion` TIMESTAMP NULL,
    `estado` VARCHAR(50) NOT NULL,
    `total` DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (`proveedor_id`) REFERENCES `proveedores`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `detalles_orden_de_compra` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `orden_de_compra_id` INT NOT NULL,
    `producto_id` INT NOT NULL,
    `cantidad` INT NOT NULL,
    `costo_unitario` DECIMAL(10, 2) NOT NULL,
    `subtotal` DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (`orden_de_compra_id`) REFERENCES `ordenes_de_compra`(`id`),
    FOREIGN KEY (`producto_id`) REFERENCES `productos`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Modificación de la tabla de productos para añadir la relación con proveedores
ALTER TABLE `productos`
ADD CONSTRAINT `fk_productos_proveedor`
FOREIGN KEY (`proveedor_id`) REFERENCES `proveedores`(`id`) ON DELETE SET NULL;


-- -----------------------------------------------------------
-- 9. VISTAS ACTUALIZADAS
-- -----------------------------------------------------------

CREATE OR REPLACE VIEW `v_clientes_pos` AS
SELECT
    c.id,
    c.nombre,
    c.apellido,
    c.telefono,
    c.fecha_registro,
    c.registration_channel,
    c.activo,
    cat.nombre as categoria_nombre,
    cat.color as categoria_color,
    cpi.rfc,
    cpi.razon_social,
    cpi.regimen_fiscal,
    cpi.codigo_postal,
    cpi.email_facturacion,
    cpi.notas,
    cpi.vendedor_asignado,
    cpi.es_frecuente,
    cpi.descuento_preferencial,
    COUNT(DISTINCT p.id) as total_pedidos,
    COALESCE(SUM(CASE WHEN p.estado IN ('PAGADO', 'ENVIADO', 'ENTREGADO') THEN p.total ELSE 0 END), 0) as monto_total_gastado,
    MAX(p.fecha_creacion) as ultima_compra
FROM clientes c
LEFT JOIN clientes_pos_info cpi ON c.id = cpi.cliente_id
LEFT JOIN categorias_cliente cat ON cpi.categoria_id = cat.id
LEFT JOIN pedidos p ON c.id = p.cliente_id
WHERE c.registration_channel = 'POS'
GROUP BY c.id, c.nombre, c.apellido, c.telefono, c.fecha_registro, c.registration_channel, c.activo,
         cat.nombre, cat.color,
         cpi.rfc, cpi.razon_social, cpi.regimen_fiscal, cpi.codigo_postal, cpi.email_facturacion,
         cpi.notas, cpi.vendedor_asignado, cpi.es_frecuente, cpi.descuento_preferencial;

-- -----------------------------------------------------------
-- 10. PROCEDIMIENTOS ALMACENADOS
-- -----------------------------------------------------------

DROP PROCEDURE IF EXISTS `sp_buscar_clientes_pos`;

DELIMITER //

CREATE PROCEDURE `sp_buscar_clientes_pos`(
    IN p_termino_busqueda VARCHAR(255)
)
BEGIN
    SELECT
        c.id, c.nombre, c.apellido, c.telefono, c.activo,
        cpi.rfc, cpi.razon_social, cpi.es_frecuente,
        cat.nombre as categoria,
        COUNT(DISTINCT p.id) AS total_pedidos
    FROM clientes c
    LEFT JOIN clientes_pos_info cpi ON c.id = cpi.cliente_id
    LEFT JOIN categorias_cliente cat ON cpi.categoria_id = cat.id
    LEFT JOIN pedidos p ON c.id = p.cliente_id
    WHERE c.registration_channel = 'POS'
        AND (
            LOWER(c.nombre) LIKE LOWER(CONCAT('%', p_termino_busqueda, '%'))
            OR LOWER(c.apellido) LIKE LOWER(CONCAT('%', p_termino_busqueda, '%'))
            OR c.telefono LIKE CONCAT('%', p_termino_busqueda, '%')
            OR cpi.rfc LIKE CONCAT('%', p_termino_busqueda, '%')
            OR LOWER(cpi.razon_social) LIKE LOWER(CONCAT('%', p_termino_busqueda, '%'))
        )
    GROUP BY c.id, c.nombre, c.apellido, c.telefono, c.activo, cpi.rfc, cpi.razon_social, cpi.es_frecuente, cat.nombre
    ORDER BY c.fecha_registro DESC
    LIMIT 50;
END //

DELIMITER ;

-- =====================================================================
-- 11. DATOS INICIALES (DATA SEED)
-- =====================================================================

-- Roles
INSERT IGNORE INTO `roles` (`nombre`) VALUES
    ('ROLE_USER'),
    ('ROLE_PRODUCT_MANAGER'),
    ('ROLE_ORDER_MANAGER'),
    ('ROLE_SUPER_ADMIN');

-- Categorías de Cliente por Defecto
INSERT INTO `categorias_cliente` (`nombre`, `clave`, `color`, `descripcion`) VALUES
('General', 'GENERAL', '#6b7280', 'Cliente estándar'),
('Mayorista', 'MAYORISTA', '#2563eb', 'Cliente con volumen alto de compra'),
('VIP', 'VIP', '#f59e0b', 'Cliente muy importante o recurrente'),
('Empleado', 'EMPLEADO', '#10b981', 'Descuento de personal');

-- Usuario Invitado POS (CORREGIDO CON FROM DUAL)
INSERT INTO usuarios (email, password, enabled)
SELECT 'invitado_pos@ecommerce.com', '$2a$10$XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM usuarios WHERE email = 'invitado_pos@ecommerce.com');

SELECT id INTO @usuario_invitado_id FROM usuarios WHERE email = 'invitado_pos@ecommerce.com' LIMIT 1;

-- Cliente Invitado (CORREGIDO CON FROM DUAL)
INSERT INTO clientes (nombre, apellido, usuario_id, registration_channel, creado_por, activo)
SELECT 'Cliente', 'Invitado', @usuario_invitado_id, 'POS', 'system', TRUE
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM clientes WHERE usuario_id = @usuario_invitado_id);

SELECT id INTO @cliente_invitado_id FROM clientes WHERE usuario_id = @usuario_invitado_id LIMIT 1;

-- Info POS Invitado (CORREGIDO CON FROM DUAL)
SELECT id INTO @cat_general_id FROM categorias_cliente WHERE clave = 'GENERAL' LIMIT 1;

INSERT INTO clientes_pos_info (cliente_id, rfc, razon_social, notas, es_frecuente, categoria_id)
SELECT @cliente_invitado_id, 'XAXX010101000', 'PÚBLICO EN GENERAL', 'Cliente predeterminado', FALSE, @cat_general_id
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM clientes_pos_info WHERE cliente_id = @cliente_invitado_id);

-- Dirección Invitado (CORREGIDO CON FROM DUAL)
INSERT INTO direcciones (calle, ciudad, codigo_postal, pais, cliente_id)
SELECT 'Mostrador', 'Tienda', '00000', 'MX', @cliente_invitado_id
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM direcciones WHERE cliente_id = @cliente_invitado_id);

-- =================================================================================================
-- NOTA: El usuario ADMIN se creará vía Java con AdminInitializer.java
-- =================================================================================================

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;