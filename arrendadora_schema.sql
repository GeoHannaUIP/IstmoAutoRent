-- Base de datos para una arrendadora que vende y alquila vehículos.
-- Incluye órdenes de mantenimiento y chapistería para la flota propia.
-- Versión inicial para MySQL 8.0.

CREATE DATABASE IF NOT EXISTS arrendadora_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE arrendadora_db;

-- 1. Catálogos y flota

CREATE TABLE IF NOT EXISTS marca (
  id_marca INT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(60) NOT NULL,
  PRIMARY KEY (id_marca),
  CONSTRAINT uq_marca_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS modelo (
  id_modelo INT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_marca INT UNSIGNED NOT NULL,
  nombre VARCHAR(80) NOT NULL,
  tipo_vehiculo VARCHAR(40) NULL,
  PRIMARY KEY (id_modelo),
  CONSTRAINT uq_modelo_marca_nombre UNIQUE (id_marca, nombre),
  CONSTRAINT fk_modelo_marca
    FOREIGN KEY (id_marca) REFERENCES marca (id_marca)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vehiculo (
  id_vehiculo INT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_modelo INT UNSIGNED NOT NULL,
  placa VARCHAR(15) NOT NULL,
  vin VARCHAR(25) NOT NULL,
  anio SMALLINT UNSIGNED NOT NULL,
  color VARCHAR(30) NULL,
  kilometraje_actual INT UNSIGNED NOT NULL DEFAULT 0,
  costo_adquisicion DECIMAL(12,2) NOT NULL,
  fecha_adquisicion DATE NOT NULL,
  estado ENUM('disponible', 'en_taller', 'vendido', 'inactivo') NOT NULL DEFAULT 'disponible',
  PRIMARY KEY (id_vehiculo),
  CONSTRAINT uq_vehiculo_placa UNIQUE (placa),
  CONSTRAINT uq_vehiculo_vin UNIQUE (vin),
  CONSTRAINT chk_vehiculo_costo CHECK (costo_adquisicion >= 0),
  CONSTRAINT fk_vehiculo_modelo
    FOREIGN KEY (id_modelo) REFERENCES modelo (id_modelo)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 2. Personas

CREATE TABLE IF NOT EXISTS cliente (
  id_cliente INT UNSIGNED NOT NULL AUTO_INCREMENT,
  tipo_identificacion VARCHAR(20) NOT NULL,
  numero_identificacion VARCHAR(30) NOT NULL,
  nombres VARCHAR(80) NOT NULL,
  apellidos VARCHAR(80) NOT NULL,
  telefono VARCHAR(25) NULL,
  correo VARCHAR(100) NULL,
  direccion VARCHAR(200) NULL,
  PRIMARY KEY (id_cliente),
  CONSTRAINT uq_cliente_identificacion UNIQUE (tipo_identificacion, numero_identificacion)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS empleado (
  id_empleado INT UNSIGNED NOT NULL AUTO_INCREMENT,
  identificacion VARCHAR(30) NOT NULL,
  nombres VARCHAR(80) NOT NULL,
  apellidos VARCHAR(80) NOT NULL,
  cargo VARCHAR(50) NOT NULL,
  telefono VARCHAR(25) NULL,
  correo VARCHAR(100) NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id_empleado),
  CONSTRAINT uq_empleado_identificacion UNIQUE (identificacion)
) ENGINE=InnoDB;

-- 3. Operaciones comerciales

CREATE TABLE IF NOT EXISTS alquiler (
  id_alquiler INT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_vehiculo INT UNSIGNED NOT NULL,
  id_cliente INT UNSIGNED NOT NULL,
  id_empleado INT UNSIGNED NOT NULL,
  fecha_inicio DATETIME NOT NULL,
  fecha_fin DATETIME NOT NULL,
  fecha_devolucion_real DATETIME NULL,
  tarifa_diaria DECIMAL(10,2) NOT NULL,
  deposito DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  kilometraje_salida INT UNSIGNED NOT NULL,
  kilometraje_entrada INT UNSIGNED NULL,
  estado ENUM('reservado', 'activo', 'finalizado', 'cancelado') NOT NULL DEFAULT 'reservado',
  PRIMARY KEY (id_alquiler),
  INDEX idx_alquiler_vehiculo_fechas (id_vehiculo, fecha_inicio, fecha_fin, estado),
  CONSTRAINT chk_alquiler_fechas CHECK (fecha_fin > fecha_inicio),
  CONSTRAINT chk_alquiler_devolucion CHECK (
    fecha_devolucion_real IS NULL OR fecha_devolucion_real >= fecha_inicio
  ),
  CONSTRAINT chk_alquiler_tarifa CHECK (tarifa_diaria >= 0),
  CONSTRAINT chk_alquiler_deposito CHECK (deposito >= 0),
  CONSTRAINT chk_alquiler_kilometraje CHECK (
    kilometraje_entrada IS NULL OR kilometraje_entrada >= kilometraje_salida
  ),
  CONSTRAINT fk_alquiler_vehiculo
    FOREIGN KEY (id_vehiculo) REFERENCES vehiculo (id_vehiculo)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_alquiler_cliente
    FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_alquiler_empleado
    FOREIGN KEY (id_empleado) REFERENCES empleado (id_empleado)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- Esta tabla guarda ventas finalizadas. Un vehículo solo puede tener una venta.
CREATE TABLE IF NOT EXISTS venta (
  id_venta INT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_vehiculo INT UNSIGNED NOT NULL,
  id_cliente INT UNSIGNED NOT NULL,
  id_empleado INT UNSIGNED NOT NULL,
  fecha_venta DATETIME NOT NULL,
  precio_venta DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (id_venta),
  CONSTRAINT uq_venta_vehiculo UNIQUE (id_vehiculo),
  CONSTRAINT chk_venta_precio CHECK (precio_venta >= 0),
  CONSTRAINT fk_venta_vehiculo
    FOREIGN KEY (id_vehiculo) REFERENCES vehiculo (id_vehiculo)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_venta_cliente
    FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_venta_empleado
    FOREIGN KEY (id_empleado) REFERENCES empleado (id_empleado)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 4. Taller interno: mantenimiento y chapistería

CREATE TABLE IF NOT EXISTS servicio_taller (
  id_servicio INT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(100) NOT NULL,
  categoria ENUM('mantenimiento', 'chapisteria') NOT NULL,
  descripcion VARCHAR(250) NULL,
  PRIMARY KEY (id_servicio),
  CONSTRAINT uq_servicio_nombre_categoria UNIQUE (nombre, categoria)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS orden_trabajo (
  id_orden INT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_vehiculo INT UNSIGNED NOT NULL,
  id_empleado_responsable INT UNSIGNED NOT NULL,
  fecha_apertura DATETIME NOT NULL,
  fecha_cierre DATETIME NULL,
  descripcion_problema VARCHAR(300) NOT NULL,
  diagnostico VARCHAR(500) NULL,
  estado ENUM('abierta', 'diagnostico', 'en_proceso', 'finalizada', 'cancelada')
    NOT NULL DEFAULT 'abierta',
  PRIMARY KEY (id_orden),
  CONSTRAINT chk_orden_fechas CHECK (
    fecha_cierre IS NULL OR fecha_cierre >= fecha_apertura
  ),
  CONSTRAINT fk_orden_vehiculo
    FOREIGN KEY (id_vehiculo) REFERENCES vehiculo (id_vehiculo)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_orden_empleado
    FOREIGN KEY (id_empleado_responsable) REFERENCES empleado (id_empleado)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS detalle_orden_trabajo (
  id_detalle INT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_orden INT UNSIGNED NOT NULL,
  id_servicio INT UNSIGNED NOT NULL,
  cantidad DECIMAL(8,2) NOT NULL DEFAULT 1.00,
  costo_unitario_mano_obra DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (id_detalle),
  CONSTRAINT chk_detalle_cantidad CHECK (cantidad > 0),
  CONSTRAINT chk_detalle_costo CHECK (costo_unitario_mano_obra >= 0),
  CONSTRAINT fk_detalle_orden
    FOREIGN KEY (id_orden) REFERENCES orden_trabajo (id_orden)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_detalle_servicio
    FOREIGN KEY (id_servicio) REFERENCES servicio_taller (id_servicio)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;


-- 5. Seguridad y acceso a la aplicación

CREATE TABLE IF NOT EXISTS rol (
  id_rol INT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(30) NOT NULL,
  descripcion VARCHAR(150) NULL,
  PRIMARY KEY (id_rol),
  CONSTRAINT uq_rol_nombre UNIQUE (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS usuario (
  id_usuario INT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_empleado INT UNSIGNED NOT NULL,
  id_rol INT UNSIGNED NOT NULL,
  nombre_usuario VARCHAR(50) NOT NULL,
  contrasena_hash VARCHAR(255) NOT NULL,
  activo BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id_usuario),
  CONSTRAINT uq_usuario_empleado UNIQUE (id_empleado),
  CONSTRAINT uq_usuario_nombre UNIQUE (nombre_usuario),
  CONSTRAINT fk_usuario_empleado
    FOREIGN KEY (id_empleado) REFERENCES empleado (id_empleado)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_usuario_rol
    FOREIGN KEY (id_rol) REFERENCES rol (id_rol)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

INSERT IGNORE INTO rol (nombre, descripcion) VALUES
  ('ADMINISTRADOR', 'Acceso completo a los módulos del sistema'),
  ('VENDEDOR', 'Gestión de clientes, vehículos, alquileres y ventas'),
  ('TALLER', 'Gestión de vehículos y órdenes de trabajo');
