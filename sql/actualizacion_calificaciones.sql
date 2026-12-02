-- Actualiza la escala anterior de 0 a 10 a cuatro parciales de 0 a 100.
-- Ejecutar con la app cerrada. Las filas mantienen sus IDs e inscripciones.
-- Puede repetirse: solo convierte cuando nota sigue siendo DECIMAL(4,2).

USE escuela;

DELIMITER //

DROP PROCEDURE IF EXISTS actualizar_calificaciones_100//

CREATE PROCEDURE actualizar_calificaciones_100()
BEGIN
    DECLARE precision_nota INT;
    DECLARE escala_nota INT;
    DECLARE quitar_checks TEXT;

    SELECT NUMERIC_PRECISION, NUMERIC_SCALE
    INTO precision_nota, escala_nota
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'calificaciones' AND COLUMN_NAME = 'nota';

    IF precision_nota IS NULL OR escala_nota <> 2 OR precision_nota NOT IN (4, 5) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'La columna nota no tiene la estructura esperada.';
    END IF;

    -- Se revisan los datos antes de modificar la tabla.
    IF EXISTS (SELECT 1 FROM calificaciones WHERE parcial NOT BETWEEN 1 AND 4) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hay parciales fuera de 1 a 4. Revisalos antes de actualizar.';
    END IF;

    IF precision_nota = 4 THEN
        IF EXISTS (SELECT 1 FROM calificaciones WHERE nota NOT BETWEEN 0 AND 10) THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hay notas fuera de la escala anterior de 0 a 10.';
        END IF;

        -- Conserva la nota original hasta que termine la conversion.
        -- Si hubo una interrupcion, se recalcula esta columna desde el original.
        IF NOT EXISTS (
            SELECT 1 FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'calificaciones' AND COLUMN_NAME = 'nota_100'
        ) THEN
            ALTER TABLE calificaciones ADD COLUMN nota_100 DECIMAL(5, 2);
        END IF;
        UPDATE calificaciones SET nota_100 = nota * 10;

        -- Los nombres de los CHECK anteriores fueron generados por MySQL.
        SELECT GROUP_CONCAT(CONCAT('DROP CHECK `', REPLACE(t.CONSTRAINT_NAME, '`', '``'), '`') SEPARATOR ', ')
        INTO quitar_checks
        FROM information_schema.TABLE_CONSTRAINTS t
        JOIN information_schema.CHECK_CONSTRAINTS c
          ON c.CONSTRAINT_SCHEMA = t.CONSTRAINT_SCHEMA AND c.CONSTRAINT_NAME = t.CONSTRAINT_NAME
        WHERE t.CONSTRAINT_SCHEMA = DATABASE() AND t.TABLE_NAME = 'calificaciones'
          AND t.CONSTRAINT_TYPE = 'CHECK'
          AND (c.CHECK_CLAUSE LIKE '%nota%' OR c.CHECK_CLAUSE LIKE '%parcial%');

        -- El cambio de columna y las nuevas restricciones se aplican juntos.
        SET @sql_calificaciones = CONCAT(
            'ALTER TABLE calificaciones ',
            IF(quitar_checks IS NULL, '', CONCAT(quitar_checks, ', ')),
            'DROP COLUMN nota, CHANGE COLUMN nota_100 nota DECIMAL(5,2) NOT NULL, ',
            'ADD CONSTRAINT chk_calificaciones_parcial CHECK (parcial BETWEEN 1 AND 4), ',
            'ADD CONSTRAINT chk_calificaciones_nota CHECK (nota BETWEEN 0 AND 100)'
        );
        PREPARE cambio FROM @sql_calificaciones;
        EXECUTE cambio;
        DEALLOCATE PREPARE cambio;
        SET @sql_calificaciones = NULL;
        SELECT 'Calificaciones convertidas a escala de 0 a 100.' AS resultado;
    ELSE
        IF (
            SELECT COUNT(*)
            FROM information_schema.TABLE_CONSTRAINTS
            WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'calificaciones'
              AND CONSTRAINT_TYPE = 'CHECK'
              AND CONSTRAINT_NAME IN ('chk_calificaciones_parcial', 'chk_calificaciones_nota')
        ) <> 2 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Revisa las restricciones de calificaciones antes de continuar.';
        END IF;
        SELECT 'La escala de 0 a 100 ya estaba aplicada. Las notas se conservan.' AS resultado;
    END IF;
END//

CALL actualizar_calificaciones_100()//

DROP PROCEDURE actualizar_calificaciones_100//

DELIMITER ;
