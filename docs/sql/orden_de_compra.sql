-- Creación de la tabla de proveedores
CREATE TABLE proveedores (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(200) NOT NULL,
    contacto_principal VARCHAR(100),
    email_contacto VARCHAR(100),
    telefono_contacto VARCHAR(50),
    direccion TEXT,
    rfc VARCHAR(13),
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    notas TEXT
);

-- Creación de la tabla de órdenes de compra
CREATE TABLE ordenes_de_compra (
    id INT AUTO_INCREMENT PRIMARY KEY,
    proveedor_id INT NOT NULL,
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_recepcion TIMESTAMP NULL,
    estado VARCHAR(50) NOT NULL,
    total DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (proveedor_id) REFERENCES proveedores(id)
);

-- Creación de la tabla de detalles de órdenes de compra
CREATE TABLE detalles_orden_de_compra (
    id INT AUTO_INCREMENT PRIMARY KEY,
    orden_de_compra_id INT NOT NULL,
    producto_id INT NOT NULL,
    cantidad INT NOT NULL,
    costo_unitario DECIMAL(10, 2) NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (orden_de_compra_id) REFERENCES ordenes_de_compra(id),
    FOREIGN KEY (producto_id) REFERENCES productos(id)
);

-- Modificación de la tabla de productos para añadir la relación con proveedores
ALTER TABLE productos
ADD COLUMN proveedor_id INT,
ADD FOREIGN KEY (proveedor_id) REFERENCES proveedores(id);
