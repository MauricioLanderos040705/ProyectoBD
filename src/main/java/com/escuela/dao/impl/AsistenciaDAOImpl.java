package com.escuela.dao.impl;

import com.escuela.dao.AsistenciaDAO;
import com.escuela.model.Asistencia;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Date;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AsistenciaDAOImpl implements AsistenciaDAO {

    @Override
    public List<Asistencia> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Asistencia> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Asistencia> asistencias = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT ast.id AS asistencia_id, ast.fecha AS fecha_asistencia, ast.presente,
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
                FROM asistencias ast
                JOIN inscripciones i ON i.id = ast.inscripcion_id
                JOIN alumnos al ON al.id = i.alumno_id
                JOIN carreras c ON c.id = al.carrera_id
                JOIN grupos g ON g.id = i.grupo_id
                JOIN materias m ON m.id = g.materia_id
                JOIN departamentos dm ON dm.id = m.departamento_id
                JOIN profesores p ON p.id = g.profesor_id
                JOIN departamentos dp ON dp.id = p.departamento_id
                JOIN periodos pe ON pe.id = g.periodo_id
                JOIN aulas a ON a.id = g.aula_id
                WHERE CAST(ast.id AS CHAR) = ? OR CAST(i.id AS CHAR) = ? OR CAST(g.id AS CHAR) = ?
                   OR CONCAT(al.nombre, ' ', al.apellidos) LIKE ? ESCAPE '!'
                   OR al.correo LIKE ? ESCAPE '!'
                   OR m.nombre LIKE ? ESCAPE '!'
                   OR pe.nombre LIKE ? ESCAPE '!'
                ORDER BY ast.fecha DESC, ast.id DESC
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            consulta.setString(2, filtro);
            consulta.setString(3, filtro);
            for (int parametro = 4; parametro <= 7; parametro++) {
                consulta.setString(parametro, patron);
            }
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    asistencias.add(new Asistencia(resultado.getInt("asistencia_id"), InscripcionDAOImpl.leerInscripcion(resultado),
                            resultado.getDate("fecha_asistencia").toLocalDate(), resultado.getBoolean("presente")));
                }
            }
        }
        return asistencias;
    }

    @Override
    public void guardar(Asistencia asistencia) throws SQLException {
        Sesion.exigirAdministrador();
        validar(asistencia);
        String sql = "INSERT INTO asistencias (inscripcion_id, fecha, presente) VALUES (?, ?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, asistencia);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del registro.");
                }
                asistencia.setId(claves.getInt(1));
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe una asistencia para esa inscripción y fecha.", e);
            }
            throw e;
        }
    }

    @Override
    public void actualizar(Asistencia asistencia) throws SQLException {
        Sesion.exigirAdministrador();
        validar(asistencia);
        String sql = "UPDATE asistencias SET inscripcion_id = ?, fecha = ?, presente = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, asistencia);
            consulta.setInt(4, asistencia.getId());
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe una asistencia para esa inscripción y fecha.", e);
            }
            throw e;
        }
    }

    private void validar(Asistencia asistencia) {
        if (asistencia.getInscripcion() == null || asistencia.getInscripcion().getId() < 1) {
            throw new IllegalArgumentException("Selecciona una inscripción.");
        }
        if (asistencia.getFecha() == null || asistencia.getFecha().getYear() < 1000
                || asistencia.getFecha().getYear() > 9999) {
            throw new IllegalArgumentException("Selecciona una fecha con un año entre 1000 y 9999.");
        }
    }

    private void prepararDatos(PreparedStatement consulta, Asistencia asistencia) throws SQLException {
        consulta.setInt(1, asistencia.getInscripcion().getId());
        consulta.setDate(2, Date.valueOf(asistencia.getFecha()));
        consulta.setBoolean(3, asistencia.isPresente());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM asistencias WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        }
    }
}
