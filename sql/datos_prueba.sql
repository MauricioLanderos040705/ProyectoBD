-- Datos ficticios para probar una inscripción.
-- Ejecutar una vez en una base de pruebas después de esquema.sql.

USE escuela;

START TRANSACTION;

-- Catálogos necesarios

INSERT INTO carreras (nombre, duracion_semestres)
VALUES ('Ingeniería en Sistemas Computacionales', 9);
SET @carrera_id = LAST_INSERT_ID();

INSERT INTO departamentos (nombre)
VALUES ('Sistemas');
SET @departamento_id = LAST_INSERT_ID();

INSERT INTO periodos (nombre, inicio, fin)
VALUES ('2026-2', '2026-08-17', '2026-12-11');
SET @periodo_id = LAST_INSERT_ID();

INSERT INTO aulas (edificio, numero, capacidad)
VALUES ('A', '101', 30);
SET @aula_id = LAST_INSERT_ID();

-- Importes ficticios para probar el módulo de pagos.

INSERT INTO conceptos_pago (descripcion, monto_base)
VALUES ('Inscripción', 1500.00),
       ('Colegiatura', 1200.00);

-- Alta del alumno y datos para crear el grupo

INSERT INTO alumnos (nombre, apellidos, fecha_nacimiento, correo, carrera_id)
VALUES ('Sofía', 'Rivera Luna', '2006-04-12', 'sofia.rivera@example.com', @carrera_id);
SET @alumno_id = LAST_INSERT_ID();

INSERT INTO profesores (nombre, apellidos, correo, departamento_id)
VALUES ('Daniel', 'Torres Vega', 'daniel.torres@example.com', @departamento_id);
SET @profesor_id = LAST_INSERT_ID();

INSERT INTO materias (nombre, creditos, departamento_id)
VALUES ('Bases de Datos', 5, @departamento_id);
SET @materia_id = LAST_INSERT_ID();

INSERT INTO plan_estudios (carrera_id, materia_id, semestre)
VALUES (@carrera_id, @materia_id, 1);

INSERT INTO grupos (materia_id, profesor_id, periodo_id, aula_id, cupo)
VALUES (@materia_id, @profesor_id, @periodo_id, @aula_id, 25);
SET @grupo_id = LAST_INSERT_ID();

-- Inscripción del alumno en el grupo

INSERT INTO inscripciones (alumno_id, grupo_id, fecha)
VALUES (@alumno_id, @grupo_id, '2026-08-18');

COMMIT;

-- Consultar el resultado de la inscripción

SELECT
    i.id AS inscripcion_id,
    CONCAT(a.nombre, ' ', a.apellidos) AS alumno,
    g.id AS grupo_id,
    m.nombre AS materia,
    i.fecha
FROM inscripciones i
JOIN alumnos a ON a.id = i.alumno_id
JOIN grupos g ON g.id = i.grupo_id
JOIN materias m ON m.id = g.materia_id
WHERE i.alumno_id = @alumno_id AND i.grupo_id = @grupo_id;
