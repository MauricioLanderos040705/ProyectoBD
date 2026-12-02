-- Ejecutar en una base existente antes de iniciar esta versión de la app.
-- Agrega usuarios conservando los datos escolares. Puede ejecutarse nuevamente.

USE escuela;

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
