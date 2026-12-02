package com.escuela.dao.impl;

import com.escuela.dao.CalificacionDAO;
import com.escuela.model.Calificacion;
import com.escuela.service.CalificacionesService;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CalificacionDAOImpl implements CalificacionDAO {

    @Override
    public List<Calificacion> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Calificacion> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Calificacion> calificaciones = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT cal.id AS calificacion_id, cal.parcial, cal.nota,
                       i.id AS inscripcion_id, i.fecha,
                       al.id AS alumno_id, al.nombre AS alumno_nombre, al.apellidos AS alumno_apellidos,
                       al.fecha_nacimiento, al.correo AS alumno_correo,
                       c.id AS carrera_id, c.nombre AS carrera_nombre, c.duracion_semestres,
                       g.id AS grupo_id, g.cupo,
                       m.id AS materia_id, m.nombre AS materia_nombre, m.creditos,
                       dm.id AS materia_departamento_id, dm.nombre AS materia_departamento_nombre,
                       p.id AS profesor_id, p.nombre AS profesor_nombre, p.apellidos, p.correo,
                       dp.id AS profesor_departamento_id, dp.nombre AS profesor_departamento_nombre,
                       pe.id AS periodo_id, pe.nombre AS periodo_nombre, pe.inicio, pe.fin,
                       a.id AS aula_id, a.edificio, a.numero, a.capacidad
                FROM calificaciones cal
                JOIN inscripciones i ON i.id = cal.inscripcion_id
                JOIN alumnos al ON al.id = i.alumno_id
                JOIN carreras c ON c.id = al.carrera_id
                JOIN grupos g ON g.id = i.grupo_id
                JOIN materias m ON m.id = g.materia_id
                JOIN departamentos dm ON dm.id = m.departamento_id
                JOIN profesores p ON p.id = g.profesor_id
                JOIN departamentos dp ON dp.id = p.departamento_id
                JOIN periodos pe ON pe.id = g.periodo_id
                JOIN aulas a ON a.id = g.aula_id
                WHERE CAST(cal.id AS CHAR) = ? OR CAST(i.id AS CHAR) = ? OR CAST(g.id AS CHAR) = ?
                   OR CONCAT(al.nombre, ' ', al.apellidos) LIKE ? ESCAPE '!'
                   OR al.correo LIKE ? ESCAPE '!'
                   OR m.nombre LIKE ? ESCAPE '!'
                   OR pe.nombre LIKE ? ESCAPE '!'
                ORDER BY cal.id DESC
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            validarEsquema(conexion);
            consulta.setString(1, filtro);
            consulta.setString(2, filtro);
            consulta.setString(3, filtro);
            for (int parametro = 4; parametro <= 7; parametro++) {
                consulta.setString(parametro, patron);
            }
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    calificaciones.add(new Calificacion(resultado.getInt("calificacion_id"), InscripcionDAOImpl.leerInscripcion(resultado),
                            resultado.getInt("parcial"), resultado.getBigDecimal("nota")));
                }
            }
        }
        return calificaciones;
    }

    @Override
    public void guardar(Calificacion calificacion) throws SQLException {
        Sesion.exigirAdministrador();
        validar(calificacion);
        String sql = "INSERT INTO calificaciones (inscripcion_id, parcial, nota) VALUES (?, ?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            validarEsquema(conexion);
            prepararDatos(consulta, calificacion);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del registro.");
                }
                calificacion.setId(claves.getInt(1));
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe una calificación para esa inscripción y parcial.", e);
            }
            throw e;
        }
    }

    @Override
    public void actualizar(Calificacion calificacion) throws SQLException {
        Sesion.exigirAdministrador();
        validar(calificacion);
        String sql = "UPDATE calificaciones SET inscripcion_id = ?, parcial = ?, nota = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            validarEsquema(conexion);
            prepararDatos(consulta, calificacion);
            consulta.setInt(4, calificacion.getId());
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe una calificación para esa inscripción y parcial.", e);
            }
            throw e;
        }
    }

    private void validar(Calificacion calificacion) {
        if (calificacion.getInscripcion() == null || calificacion.getInscripcion().getId() < 1) {
            throw new IllegalArgumentException("Selecciona una inscripción.");
        }
        CalificacionesService.validar(calificacion.getParcial(), calificacion.getNota());
    }

    private void prepararDatos(PreparedStatement consulta, Calificacion calificacion) throws SQLException {
        consulta.setInt(1, calificacion.getInscripcion().getId());
        consulta.setInt(2, calificacion.getParcial());
        consulta.setBigDecimal(3, calificacion.getNota());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM calificaciones WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            validarEsquema(conexion);
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        }
    }

    // Evita mezclar notas antiguas de 0 a 10 con la escala actual.
    static void validarEsquema(Connection conexion) throws SQLException {
        String sql = """
                SELECT NUMERIC_PRECISION, NUMERIC_SCALE
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'calificaciones' AND COLUMN_NAME = 'nota'
                """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {
            if (!resultado.next() || resultado.getInt("NUMERIC_PRECISION") != 5
                    || resultado.getInt("NUMERIC_SCALE") != 2) {
                throw new IllegalArgumentException("Ejecuta sql/actualizacion_calificaciones.sql antes de usar calificaciones o boletas.");
            }
        }
    }
}
