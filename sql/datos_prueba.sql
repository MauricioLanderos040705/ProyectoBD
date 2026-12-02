-- 2. Datos ficticios para probar todos los módulos.
-- Ejecutar una sola vez sobre una base recién creada con esquema.sql.
-- Accesos de demostración:
--   admin / AdminPrueba2026!
--   1, 2 o 3 / AlumnoPrueba2026!
-- Las contraseñas se guardan como hashes PBKDF2, con una sal diferente por cuenta.

USE escuela;

START TRANSACTION;

-- Catálogos

INSERT INTO carreras (id, nombre, duracion_semestres) VALUES
(1, 'Ingeniería en Sistemas Computacionales', 9),
(2, 'Administración', 8);

INSERT INTO departamentos (id, nombre) VALUES
(1, 'Sistemas'), (2, 'Ciencias Básicas'), (3, 'Económico Administrativo');

INSERT INTO periodos (id, nombre, inicio, fin) VALUES
(1, '2026-2', '2026-08-17', '2026-12-11');

INSERT INTO aulas (id, edificio, numero, capacidad) VALUES
(1, 'A', '101', 30), (2, 'B', '201', 25), (3, 'A', '102', 20);

INSERT INTO conceptos_pago (id, descripcion, monto_base) VALUES
(1, 'Inscripción', 1500.00), (2, 'Colegiatura', 1200.00), (3, 'Credencial', 100.00);

-- Personas

INSERT INTO alumnos (id, nombre, apellidos, fecha_nacimiento, correo, carrera_id) VALUES
(1, 'Sofía', 'Rivera Luna', '2006-04-12', 'sofia.rivera@example.com', 1),
(2, 'Luis', 'Hernández Soto', '2005-09-21', 'luis.hernandez@example.com', 1),
(3, 'Ana', 'Martínez Díaz', '2006-02-15', 'ana.martinez@example.com', 2);

INSERT INTO profesores (id, nombre, apellidos, correo, departamento_id) VALUES
(1, 'Daniel', 'Torres Vega', 'daniel.torres@example.com', 1),
(2, 'Laura', 'Méndez Ruiz', 'laura.mendez@example.com', 2),
(3, 'Marco', 'Vega López', 'marco.vega@example.com', 3);

-- Planes, grupos y horarios

INSERT INTO materias (id, nombre, creditos, departamento_id) VALUES
(1, 'Bases de Datos', 5, 1), (2, 'Programación', 5, 1), (3, 'Matemáticas', 4, 2),
(4, 'Contabilidad', 5, 3), (5, 'Fundamentos de Administración', 4, 3);

INSERT INTO plan_estudios (carrera_id, materia_id, semestre) VALUES
(1, 1, 4), (1, 2, 2), (1, 3, 1),
(2, 3, 1), (2, 4, 2), (2, 5, 1);

INSERT INTO grupos (id, materia_id, profesor_id, periodo_id, aula_id, cupo) VALUES
(1, 1, 1, 1, 1, 25), (2, 2, 1, 1, 2, 20), (3, 3, 2, 1, 3, 20),
(4, 4, 3, 1, 2, 20), (5, 5, 3, 1, 1, 25);

INSERT INTO horarios (id, grupo_id, dia, hora_inicio, hora_fin) VALUES
(1, 1, 1, '08:00:00', '10:00:00'), (2, 1, 3, '08:00:00', '10:00:00'),
(3, 2, 2, '10:00:00', '12:00:00'), (4, 3, 4, '08:00:00', '10:00:00'),
(5, 4, 1, '10:00:00', '12:00:00'), (6, 5, 3, '10:00:00', '12:00:00');

-- Inscripciones: Matemáticas se comparte entre las dos carreras.

INSERT INTO inscripciones (id, alumno_id, grupo_id, fecha) VALUES
(1, 1, 1, '2026-08-18'), (2, 1, 2, '2026-08-18'), (3, 1, 3, '2026-08-18'),
(4, 2, 1, '2026-08-18'), (5, 2, 3, '2026-08-18'),
(6, 3, 3, '2026-08-18'), (7, 3, 4, '2026-08-18'), (8, 3, 5, '2026-08-18');

-- Ejemplos de aprobada, reprobada y pendiente. Las notas usan escala de 0 a 100.

INSERT INTO calificaciones (id, inscripcion_id, parcial, nota) VALUES
(1, 1, 1, 85.00), (2, 1, 2, 90.00), (3, 1, 3, 80.00), (4, 1, 4, 95.00),
(5, 2, 1, 100.00), (6, 2, 2, 100.00), (7, 2, 3, 100.00), (8, 2, 4, 60.00),
(9, 3, 1, 75.00), (10, 3, 2, 80.00),
(11, 4, 1, 70.00), (12, 4, 2, 70.00), (13, 4, 3, 70.00), (14, 4, 4, 70.00),
(15, 5, 1, 0.00), (16, 5, 2, 65.00),
(17, 6, 1, 88.00), (18, 6, 2, 92.00), (19, 6, 3, 90.00), (20, 6, 4, 94.00),
(21, 7, 1, 80.00), (22, 7, 2, 85.00), (23, 7, 3, 90.00), (24, 7, 4, 75.00);

INSERT INTO asistencias (id, inscripcion_id, fecha, presente) VALUES
(1, 1, '2026-08-19', 1), (2, 1, '2026-08-24', 1),
(3, 2, '2026-08-18', 1), (4, 2, '2026-08-25', 0),
(5, 3, '2026-08-20', 1), (6, 4, '2026-08-19', 0),
(7, 5, '2026-08-20', 1), (8, 6, '2026-08-20', 1),
(9, 7, '2026-08-24', 1), (10, 8, '2026-08-26', 0);

-- Sofía tiene saldo de 700.00, Luis está al corriente y Ana debe 2300.00.

INSERT INTO pagos (id, alumno_id, concepto_id, monto, fecha) VALUES
(1, 1, 1, 1000.00, '2026-08-18'), (2, 1, 1, 500.00, '2026-08-19'),
(3, 1, 2, 600.00, '2026-08-21'),
(4, 2, 1, 1500.00, '2026-08-18'), (5, 2, 2, 1200.00, '2026-08-21'),
(6, 2, 3, 100.00, '2026-08-18'), (7, 3, 1, 500.00, '2026-08-18');

-- Cuentas de prueba compatibles con la clase Claves de la aplicación.

INSERT INTO usuarios (id, nombre_usuario, password_hash, rol, alumno_id) VALUES
(1, 'admin', 'pbkdf2_sha256$600000$kJzqTsxlTjjNOiqnHY7Yaw==$HwRBX/QbnLydGOGx0WbXAbDE4/fgScZDGt4LDVs1KC0=', 'ADMIN', NULL),
(2, '1', 'pbkdf2_sha256$600000$9tOamqK4wttxhHAJpUIuqQ==$oqYq3fU2Km3P6FDFHiX95Wkra66vLS1kdX0HBGIj3IM=', 'ALUMNO', 1),
(3, '2', 'pbkdf2_sha256$600000$aTeGmDPAndGsAbxgusf3+A==$aqXfmky+92Of9cvacljdZCKktbqf4gLqVQ8ya0mspK0=', 'ALUMNO', 2),
(4, '3', 'pbkdf2_sha256$600000$vw98mNwr8PiPWKKlWxkjRQ==$QmR3U7smHq8Vg8PnjxSYryBE73N3Gcjogl5Qr6IjjXE=', 'ALUMNO', 3);

COMMIT;
