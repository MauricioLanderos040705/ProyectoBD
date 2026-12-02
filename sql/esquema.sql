-- Esquema del sistema escolar para MySQL 8.0.16 o posterior.

CREATE DATABASE IF NOT EXISTS escuela
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE escuela;

-- Catálogos

CREATE TABLE IF NOT EXISTS carreras (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL UNIQUE,
    duracion_semestres TINYINT UNSIGNED NOT NULL,
    CHECK (duracion_semestres > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS departamentos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL UNIQUE
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS periodos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    inicio DATE NOT NULL,
    fin DATE NOT NULL,
    CHECK (fin >= inicio)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS aulas (
    id INT AUTO_INCREMENT PRIMARY KEY,
    edificio VARCHAR(60) NOT NULL,
    numero VARCHAR(20) NOT NULL,
    capacidad SMALLINT UNSIGNED NOT NULL,
    UNIQUE (edificio, numero),
    CHECK (capacidad > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS conceptos_pago (
    id INT AUTO_INCREMENT PRIMARY KEY,
    descripcion VARCHAR(150) NOT NULL,
    monto_base DECIMAL(10, 2) NOT NULL,
    CHECK (monto_base >= 0)
) ENGINE = InnoDB;

-- Personas

CREATE TABLE IF NOT EXISTS alumnos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    apellidos VARCHAR(120) NOT NULL,
    fecha_nacimiento DATE NOT NULL,
    correo VARCHAR(254) NOT NULL,
    carrera_id INT NOT NULL,
    FOREIGN KEY (carrera_id) REFERENCES carreras (id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS profesores (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    apellidos VARCHAR(120) NOT NULL,
    correo VARCHAR(254) NOT NULL,
    departamento_id INT NOT NULL,
    FOREIGN KEY (departamento_id) REFERENCES departamentos (id)
) ENGINE = InnoDB;

-- Organización académica

CREATE TABLE IF NOT EXISTS materias (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    creditos TINYINT UNSIGNED NOT NULL,
    departamento_id INT NOT NULL,
    FOREIGN KEY (departamento_id) REFERENCES departamentos (id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS plan_estudios (
    carrera_id INT NOT NULL,
    materia_id INT NOT NULL,
    semestre TINYINT UNSIGNED NOT NULL,
    PRIMARY KEY (carrera_id, materia_id),
    FOREIGN KEY (carrera_id) REFERENCES carreras (id),
    FOREIGN KEY (materia_id) REFERENCES materias (id),
    CHECK (semestre > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS grupos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    materia_id INT NOT NULL,
    profesor_id INT NOT NULL,
    periodo_id INT NOT NULL,
    aula_id INT NOT NULL,
    cupo SMALLINT UNSIGNED NOT NULL,
    FOREIGN KEY (materia_id) REFERENCES materias (id),
    FOREIGN KEY (profesor_id) REFERENCES profesores (id),
    FOREIGN KEY (periodo_id) REFERENCES periodos (id),
    FOREIGN KEY (aula_id) REFERENCES aulas (id),
    CHECK (cupo > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS horarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    grupo_id INT NOT NULL,
    dia TINYINT UNSIGNED NOT NULL COMMENT '1 = lunes, 7 = domingo',
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    FOREIGN KEY (grupo_id) REFERENCES grupos (id),
    UNIQUE (grupo_id, dia, hora_inicio),
    CHECK (dia BETWEEN 1 AND 7),
    CHECK (hora_inicio >= TIME '00:00:00' AND hora_fin <= TIME '23:59:59' AND hora_fin > hora_inicio)
) ENGINE = InnoDB;

-- Operación escolar

CREATE TABLE IF NOT EXISTS inscripciones (
    id INT AUTO_INCREMENT PRIMARY KEY,
    alumno_id INT NOT NULL,
    grupo_id INT NOT NULL,
    fecha DATE NOT NULL,
    FOREIGN KEY (alumno_id) REFERENCES alumnos (id),
    FOREIGN KEY (grupo_id) REFERENCES grupos (id),
    UNIQUE (alumno_id, grupo_id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS calificaciones (
    id INT AUTO_INCREMENT PRIMARY KEY,
    inscripcion_id INT NOT NULL,
    parcial TINYINT UNSIGNED NOT NULL,
    nota DECIMAL(5, 2) NOT NULL,
    FOREIGN KEY (inscripcion_id) REFERENCES inscripciones (id),
    UNIQUE (inscripcion_id, parcial),
    CONSTRAINT chk_calificaciones_parcial CHECK (parcial BETWEEN 1 AND 4),
    CONSTRAINT chk_calificaciones_nota CHECK (nota BETWEEN 0 AND 100)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS asistencias (
    id INT AUTO_INCREMENT PRIMARY KEY,
    inscripcion_id INT NOT NULL,
    fecha DATE NOT NULL,
    presente BOOLEAN NOT NULL,
    FOREIGN KEY (inscripcion_id) REFERENCES inscripciones (id),
    UNIQUE (inscripcion_id, fecha),
    CHECK (presente IN (0, 1))
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS pagos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    alumno_id INT NOT NULL,
    concepto_id INT NOT NULL,
    monto DECIMAL(10, 2) NOT NULL,
    fecha DATE NOT NULL,
    FOREIGN KEY (alumno_id) REFERENCES alumnos (id),
    FOREIGN KEY (concepto_id) REFERENCES conceptos_pago (id),
    CHECK (monto > 0)
) ENGINE = InnoDB;

-- Acceso a la aplicación

CREATE TABLE IF NOT EXISTS usuarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre_usuario VARCHAR(40) CHARACTER SET ascii COLLATE ascii_bin NOT NULL UNIQUE,
    password_hash VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    rol ENUM('ADMIN', 'ALUMNO') NOT NULL,
    alumno_id INT UNIQUE,
    FOREIGN KEY (alumno_id) REFERENCES alumnos (id),
    CHECK (
        (rol = 'ADMIN' AND alumno_id IS NULL AND nombre_usuario = 'admin')
        OR
        (rol = 'ALUMNO' AND alumno_id IS NOT NULL AND nombre_usuario = CAST(alumno_id AS CHAR))
    )
) ENGINE = InnoDB;
