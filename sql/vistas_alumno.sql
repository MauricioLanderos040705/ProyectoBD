-- Ejecutar después de actualizar usuarios y calificaciones.
-- Crea o reemplaza las vistas conservando los registros escolares.

USE escuela;

-- Consultas compartidas del portal y la boleta. Los DAO aplican los filtros de sesión.

CREATE OR REPLACE SQL SECURITY INVOKER VIEW v_materias_carrera AS
SELECT pe.carrera_id, pe.semestre,
       m.id AS materia_id, m.nombre AS materia_nombre, m.creditos,
       d.id AS departamento_id, d.nombre AS departamento_nombre
FROM plan_estudios pe
JOIN materias m ON m.id = pe.materia_id
JOIN departamentos d ON d.id = m.departamento_id;

CREATE OR REPLACE SQL SECURITY INVOKER VIEW v_grupos_carrera AS
SELECT pe.carrera_id, g.id AS grupo_id, g.cupo,
       m.id AS materia_id, m.nombre AS materia_nombre, m.creditos,
       dm.id AS materia_departamento_id, dm.nombre AS materia_departamento_nombre,
       p.id AS profesor_id, p.nombre AS profesor_nombre, p.apellidos, p.correo,
       dp.id AS profesor_departamento_id, dp.nombre AS profesor_departamento_nombre,
       per.id AS periodo_id, per.nombre AS periodo_nombre, per.inicio, per.fin,
       a.id AS aula_id, a.edificio, a.numero, a.capacidad
FROM plan_estudios pe
JOIN grupos g ON g.materia_id = pe.materia_id
JOIN materias m ON m.id = g.materia_id
JOIN departamentos dm ON dm.id = m.departamento_id
JOIN profesores p ON p.id = g.profesor_id
JOIN departamentos dp ON dp.id = p.departamento_id
JOIN periodos per ON per.id = g.periodo_id
JOIN aulas a ON a.id = g.aula_id;

CREATE OR REPLACE SQL SECURITY INVOKER VIEW v_boleta_alumno AS
SELECT i.id AS inscripcion_id, i.alumno_id, a.carrera_id,
       g.id AS grupo_id, m.nombre AS materia,
       per.id AS periodo_id, per.nombre AS periodo_nombre, i.fecha AS fecha_inscripcion,
       MAX(CASE WHEN cal.parcial = 1 THEN cal.nota END) AS parcial_1,
       MAX(CASE WHEN cal.parcial = 2 THEN cal.nota END) AS parcial_2,
       MAX(CASE WHEN cal.parcial = 3 THEN cal.nota END) AS parcial_3,
       MAX(CASE WHEN cal.parcial = 4 THEN cal.nota END) AS parcial_4,
       ROUND(AVG(cal.nota), 2) AS promedio,
       CASE
           WHEN COUNT(cal.id) < 4 THEN 'Pendiente'
           WHEN MIN(cal.nota) >= 70 THEN 'Aprobada'
           ELSE 'Reprobada'
       END AS estado
FROM inscripciones i
JOIN alumnos a ON a.id = i.alumno_id
JOIN grupos g ON g.id = i.grupo_id
JOIN materias m ON m.id = g.materia_id
JOIN periodos per ON per.id = g.periodo_id
LEFT JOIN calificaciones cal ON cal.inscripcion_id = i.id
GROUP BY i.id, i.alumno_id, a.carrera_id, g.id, m.nombre, per.id, per.nombre, i.fecha;
