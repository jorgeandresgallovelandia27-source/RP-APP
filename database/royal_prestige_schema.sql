-- ============================================================================
-- Base de Datos MySQL - Sistema Web de Agendamiento Royal Prestige
-- Incluye soporte para:
--   * Roles variables y sistema de ascensos (Experto -> Distribuidor)
--   * Jerarquía por creador (cada Distribuidor gestiona sus propios Expertos)
--   * Bloques de 4 horas con validación de cruces
--   * Geolocalización para OpenStreetMap (OSRM)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS royal_prestige_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE royal_prestige_db;

CREATE TABLE distribucion (
    id_distribucion INT AUTO_INCREMENT PRIMARY KEY,
    nombre_distribucion VARCHAR(150) NOT NULL,
    direccion_oficina VARCHAR(255) NOT NULL,
    telefono_contacto VARCHAR(30) NOT NULL,
    correo_contacto VARCHAR(150) NOT NULL,
    creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE barrio (
    id_barrio INT AUTO_INCREMENT PRIMARY KEY,
    nombre_barrio VARCHAR(120) NOT NULL,
    ciudad VARCHAR(100) NOT NULL,
    localidad_o_zona VARCHAR(100) NOT NULL,
    latitud DECIMAL(10, 8) NOT NULL,
    longitud DECIMAL(11, 8) NOT NULL,
    INDEX idx_barrio_ciudad (ciudad, localidad_o_zona)
) ENGINE=InnoDB;

CREATE TABLE usuario (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    id_distribucion INT NOT NULL,
    id_jefe INT NULL,
    id_barrio_base INT NULL,
    nombre_completo VARCHAR(150) NOT NULL,
    username VARCHAR(80) NOT NULL UNIQUE,
    correo VARCHAR(150) NOT NULL UNIQUE,
    celular VARCHAR(30) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    rol ENUM('DISTRIBUIDOR', 'EXPERTO') NOT NULL,
    rango ENUM(
        'EXPERTO_INICIAL',
        'EXPERTO_SENIOR',
        'DISTRIBUIDOR_JUNIOR',
        'DISTRIBUIDOR_NIVEL_3',
        'DISTRIBUIDOR_NIVEL_2',
        'DISTRIBUIDOR_NIVEL_1',
        'BLUE_NETWORK',
        'ROYAL_NETWORK',
        'PREMIER_NETWORK_LEADER_DT',
        'MASTER_NETWORK_LEADER',
        'ELITE_NETWORK_LEADER'
    ) NOT NULL DEFAULT 'EXPERTO_INICIAL',
    es_principal BOOLEAN NOT NULL DEFAULT FALSE,
    codigo_usuario VARCHAR(50) NOT NULL UNIQUE,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_usuario_distribucion FOREIGN KEY (id_distribucion) REFERENCES distribucion(id_distribucion),
    CONSTRAINT fk_usuario_jefe FOREIGN KEY (id_jefe) REFERENCES usuario(id_usuario) ON DELETE SET NULL,
    CONSTRAINT fk_usuario_barrio FOREIGN KEY (id_barrio_base) REFERENCES barrio(id_barrio) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE horario (
    id_horario INT AUTO_INCREMENT PRIMARY KEY,
    id_experto INT NOT NULL UNIQUE,
    CONSTRAINT fk_horario_usuario FOREIGN KEY (id_experto) REFERENCES usuario(id_usuario) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE datos_cliente (
    id_datos_cliente INT AUTO_INCREMENT PRIMARY KEY,
    nombre_cliente VARCHAR(150) NOT NULL,
    direccion VARCHAR(255) NOT NULL,
    celular VARCHAR(30) NOT NULL,
    telefono_fijo VARCHAR(30) NULL,
    id_barrio INT NOT NULL,
    latitud DECIMAL(10, 8) NULL,
    longitud DECIMAL(11, 8) NULL,
    CONSTRAINT fk_cliente_barrio FOREIGN KEY (id_barrio) REFERENCES barrio(id_barrio)
) ENGINE=InnoDB;

CREATE TABLE orden_cita (
    numero_orden INT AUTO_INCREMENT PRIMARY KEY,
    fecha_cita DATE NOT NULL,
    hora_cita TIME NOT NULL,
    duracion_estimada_horas INT NOT NULL DEFAULT 4,
    tipo_demostracion ENUM('ENTRENAMIENTO', 'COMPARTIDA', 'PERSONAL') NOT NULL,
    estado_cita ENUM(
        'PENDIENTE_ASIGNACION',
        'ASIGNADA',
        'ACEPTADA',
        'RECHAZADA_EN_REASIGNACION',
        'REALIZADA',
        'CANCELADA'
    ) NOT NULL DEFAULT 'PENDIENTE_ASIGNACION',
    observaciones_perfil_cliente TEXT NULL,
    nombre_emprendedor_novato VARCHAR(150) NULL,
    celular_emprendedor_novato VARCHAR(30) NULL,
    codigo_emprendedor_novato VARCHAR(50) NULL,
    es_compartida BOOLEAN NOT NULL DEFAULT FALSE,
    es_acompanamiento BOOLEAN NOT NULL DEFAULT FALSE,
    estado_ingredientes ENUM('SI', 'NO', 'PARCIALMENTE') NULL,
    tipo_comida VARCHAR(100) NULL,
    numero_personas INT NULL,
    cita_por VARCHAR(120) NULL,
    referido VARCHAR(150) NULL,
    visto_bueno VARCHAR(120) NULL,
    codigo_resultado ENUM('COD_72', 'COD_47', 'NP', 'PC', 'PD', 'CC') NULL,
    abrepuertas BOOLEAN NULL,
    firma_cliente BOOLEAN NULL,
    firma_imagen_base64 LONGTEXT NULL,
    auxilio DECIMAL(12, 2) NULL,
    fecha_cierre DATE NULL,
    distancia_asignacion_metros INT NULL,
    tiempo_traslado_seg INT NULL,
    id_datos_cliente INT NOT NULL,
    id_experto_asignado INT NULL,
    id_distribuidor_creador INT NULL,
    creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_duracion_cita CHECK (duracion_estimada_horas >= 4),
    CONSTRAINT fk_orden_cliente FOREIGN KEY (id_datos_cliente) REFERENCES datos_cliente(id_datos_cliente),
    CONSTRAINT fk_orden_experto FOREIGN KEY (id_experto_asignado) REFERENCES usuario(id_usuario) ON DELETE SET NULL,
    CONSTRAINT fk_orden_distribuidor FOREIGN KEY (id_distribuidor_creador) REFERENCES usuario(id_usuario) ON DELETE SET NULL,
    INDEX idx_orden_fecha_estado (fecha_cita, estado_cita)
) ENGINE=InnoDB;

CREATE TABLE bloque_horario (
    id_bloque INT AUTO_INCREMENT PRIMARY KEY,
    id_horario INT NOT NULL,
    numero_orden INT NULL,
    fecha DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin_estimada TIME NOT NULL,
    duracion_horas INT NOT NULL DEFAULT 4,
    creado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_bloque_duracion CHECK (duracion_horas >= 4),
    CONSTRAINT fk_bloque_horario FOREIGN KEY (id_horario) REFERENCES horario(id_horario) ON DELETE CASCADE,
    CONSTRAINT fk_bloque_orden FOREIGN KEY (numero_orden) REFERENCES orden_cita(numero_orden) ON DELETE SET NULL,
    INDEX idx_bloque_disp (id_horario, fecha, hora_inicio, hora_fin_estimada)
) ENGINE=InnoDB;

CREATE TABLE registro_rechazo (
    id_rechazo INT AUTO_INCREMENT PRIMARY KEY,
    numero_orden INT NOT NULL,
    id_experto INT NOT NULL,
    fecha_hora_rechazo DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motivo ENUM('UBICACION_LEJANA', 'MOTIVOS_PERSONALES', 'OTRA') NOT NULL,
    detalle_otro_motivo VARCHAR(255) NULL,
    CONSTRAINT fk_rechazo_orden FOREIGN KEY (numero_orden) REFERENCES orden_cita(numero_orden) ON DELETE CASCADE,
    CONSTRAINT fk_rechazo_experto FOREIGN KEY (id_experto) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB;

CREATE TABLE cache_distancia_maps (
    id_cache INT AUTO_INCREMENT PRIMARY KEY,
    id_barrio_origen INT NOT NULL,
    id_barrio_destino INT NOT NULL,
    distancia_metros INT NOT NULL,
    duracion_trafico_seg INT NOT NULL,
    actualizado_en TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_origen_destino (id_barrio_origen, id_barrio_destino),
    CONSTRAINT fk_cache_origen FOREIGN KEY (id_barrio_origen) REFERENCES barrio(id_barrio) ON DELETE CASCADE,
    CONSTRAINT fk_cache_destino FOREIGN KEY (id_barrio_destino) REFERENCES barrio(id_barrio) ON DELETE CASCADE
) ENGINE=InnoDB;
