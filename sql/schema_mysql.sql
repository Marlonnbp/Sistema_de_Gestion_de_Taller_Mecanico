CREATE DATABASE IF NOT EXISTS taller_mecanico
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE taller_mecanico;

DROP TABLE IF EXISTS facturas;
DROP TABLE IF EXISTS items_cotizacion;
DROP TABLE IF EXISTS ordenes_trabajo;
DROP TABLE IF EXISTS compras;
DROP TABLE IF EXISTS items_catalogo;
DROP TABLE IF EXISTS vehiculos;
DROP TABLE IF EXISTS clientes;
DROP TABLE IF EXISTS proveedores;
DROP TABLE IF EXISTS modelos;
DROP TABLE IF EXISTS marcas;
DROP TABLE IF EXISTS usuarios;

CREATE TABLE usuarios (
    login VARCHAR(50) PRIMARY KEY,
    nombre_completo VARCHAR(120) NOT NULL,
    rol ENUM('ADMINISTRADOR', 'RECEPCIONISTA', 'MECANICO') NOT NULL,
    sal VARCHAR(128) NOT NULL,
    hash_clave VARCHAR(256) NOT NULL,
    debe_cambiar_clave BOOLEAN NOT NULL DEFAULT TRUE,
    intentos_fallidos INT NOT NULL DEFAULT 0,
    bloqueado_hasta BIGINT NOT NULL DEFAULT 0,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE marcas (
    codigo VARCHAR(30) PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE modelos (
    codigo VARCHAR(30) PRIMARY KEY,
    codigo_marca VARCHAR(30) NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    tipo ENUM('SEDAN', 'HATCHBACK', 'SUV', 'PICKUP', 'VAN', 'CAMION', 'MOTOCICLETA', 'OTRO') NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_modelos_marca FOREIGN KEY (codigo_marca) REFERENCES marcas(codigo)
);

CREATE TABLE clientes (
    documento VARCHAR(20) PRIMARY KEY,
    tipo_documento ENUM('DNI', 'RUC', 'CE') NOT NULL,
    nombres VARCHAR(150) NOT NULL,
    telefono VARCHAR(20) NOT NULL,
    correo VARCHAR(120),
    direccion VARCHAR(200),
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE proveedores (
    ruc VARCHAR(15) PRIMARY KEY,
    razon_social VARCHAR(150) NOT NULL,
    contacto VARCHAR(120),
    telefono VARCHAR(20),
    correo VARCHAR(120),
    direccion VARCHAR(200),
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE vehiculos (
    placa VARCHAR(10) PRIMARY KEY,
    codigo_modelo VARCHAR(30) NOT NULL,
    anio INT NOT NULL,
    color VARCHAR(40),
    kilometraje INT NOT NULL DEFAULT 0,
    vin VARCHAR(17),
    combustible ENUM('GASOLINA', 'DIESEL', 'GLP', 'GNV', 'HIBRIDO', 'ELECTRICO') NOT NULL,
    transmision ENUM('MANUAL', 'AUTOMATICA', 'CVT') NOT NULL,
    documento_propietario VARCHAR(20) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_vehiculos_modelo FOREIGN KEY (codigo_modelo) REFERENCES modelos(codigo),
    CONSTRAINT fk_vehiculos_cliente FOREIGN KEY (documento_propietario) REFERENCES clientes(documento)
);

CREATE TABLE items_catalogo (
    codigo VARCHAR(30) PRIMARY KEY,
    tipo_item ENUM('SERVICIO', 'REPUESTO') NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    precio DECIMAL(10, 2) NOT NULL,
    stock INT,
    stock_minimo INT,
    costo DECIMAL(10, 2),
    ruc_proveedor VARCHAR(15),
    codigo_modelo_compatible VARCHAR(30),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_item_proveedor FOREIGN KEY (ruc_proveedor) REFERENCES proveedores(ruc),
    CONSTRAINT fk_item_modelo_compat FOREIGN KEY (codigo_modelo_compatible) REFERENCES modelos(codigo)
);

CREATE TABLE ordenes_trabajo (
    codigo VARCHAR(30) PRIMARY KEY,
    documento_cliente VARCHAR(20) NOT NULL,
    placa_vehiculo VARCHAR(10) NOT NULL,
    login_mecanico VARCHAR(50),
    motivo_ingreso VARCHAR(250) NOT NULL,
    fecha_ingreso DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado ENUM(
        'EN_ESPERA',
        'EN_DIAGNOSTICO',
        'COTIZADA',
        'APROBADA',
        'LISTA_PARA_ENTREGA',
        'FACTURADA',
        'ANULADA'
    ) NOT NULL DEFAULT 'EN_ESPERA',
    kilometraje_ingreso INT NOT NULL DEFAULT 0,
    nivel_combustible ENUM(
        'NO_REGISTRADO',
        'VACIO',
        'UN_CUARTO',
        'MEDIO',
        'TRES_CUARTOS',
        'LLENO'
    ) NOT NULL DEFAULT 'NO_REGISTRADO',
    observaciones VARCHAR(300) DEFAULT '',
    fecha_entrega_estimada VARCHAR(20) DEFAULT '',
    diagnostico_descripcion TEXT,
    diagnostico_fecha DATETIME,
    CONSTRAINT fk_orden_cliente FOREIGN KEY (documento_cliente) REFERENCES clientes(documento),
    CONSTRAINT fk_orden_vehiculo FOREIGN KEY (placa_vehiculo) REFERENCES vehiculos(placa),
    CONSTRAINT fk_orden_mecanico FOREIGN KEY (login_mecanico) REFERENCES usuarios(login)
);

CREATE TABLE items_cotizacion (
    id INT AUTO_INCREMENT PRIMARY KEY,
    codigo_orden VARCHAR(30) NOT NULL,
    codigo_item VARCHAR(30) NOT NULL,
    descripcion VARCHAR(120) NOT NULL,
    cantidad INT NOT NULL,
    precio_unitario DECIMAL(10, 2) NOT NULL,
    CONSTRAINT fk_cot_orden FOREIGN KEY (codigo_orden) REFERENCES ordenes_trabajo(codigo) ON DELETE CASCADE,
    CONSTRAINT fk_cot_item FOREIGN KEY (codigo_item) REFERENCES items_catalogo(codigo)
);

CREATE TABLE compras (
    numero VARCHAR(30) PRIMARY KEY,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ruc_proveedor VARCHAR(15) NOT NULL,
    codigo_item VARCHAR(30) NOT NULL,
    cantidad INT NOT NULL,
    costo_unitario DECIMAL(10, 2) NOT NULL,
    documento_referencia VARCHAR(60),
    login_usuario VARCHAR(50),
    CONSTRAINT fk_compra_proveedor FOREIGN KEY (ruc_proveedor) REFERENCES proveedores(ruc),
    CONSTRAINT fk_compra_item FOREIGN KEY (codigo_item) REFERENCES items_catalogo(codigo),
    CONSTRAINT fk_compra_usuario FOREIGN KEY (login_usuario) REFERENCES usuarios(login)
);

CREATE TABLE facturas (
    numero VARCHAR(30) PRIMARY KEY,
    fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    subtotal DECIMAL(10, 2) NOT NULL,
    igv DECIMAL(10, 2) NOT NULL,
    total DECIMAL(10, 2) NOT NULL,
    codigo_orden VARCHAR(30) NOT NULL,
    metodo_pago ENUM('NO_REGISTRADO', 'EFECTIVO', 'TARJETA', 'YAPE_PLIN', 'TRANSFERENCIA') NOT NULL,
    documento_cliente VARCHAR(20) NOT NULL,
    nombre_cliente VARCHAR(150) NOT NULL,
    descripcion_vehiculo VARCHAR(200) NOT NULL,
    CONSTRAINT fk_factura_orden FOREIGN KEY (codigo_orden) REFERENCES ordenes_trabajo(codigo)
);