package com.escuela.dao.impl;

import com.escuela.dao.AlumnoDAO;
import com.escuela.model.Alumno;
import com.escuela.model.Carrera;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AlumnoDAOImpl implements AlumnoDAO {

    @Override
    public List<Alumno> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Alumno> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Alumno> alumnos = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        // Los signos de porcentaje y guion bajo se buscan como texto literal.
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT a.id, a.nombre, a.apellidos, a.fecha_nacimiento, a.correo,
                       c.id AS carrera_id, c.nombre AS carrera_nombre
                FROM alumnos a
                JOIN carreras c ON c.id = a.carrera_id
                WHERE CONCAT(a.nombre, ' ', a.apellidos) LIKE ? ESCAPE '!'
                   OR a.correo LIKE ? ESCAPE '!'
                ORDER BY a.apellidos, a.nombre, a.id
                """;

        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, patron);
            consulta.setString(2, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Carrera carrera = new Carrera(resultado.getInt("carrera_id"),
                            resultado.getString("carrera_nombre"));
                    alumnos.add(new Alumno(resultado.getInt("id"), resultado.getString("nombre"),
                            resultado.getString("apellidos"), resultado.getDate("fecha_nacimiento").toLocalDate(),
                            resultado.getString("correo"), carrera));
                }
            }
        }
        return alumnos;
    }

    @Override
    public void guardar(Alumno alumno) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = """
                INSERT INTO alumnos (nombre, apellidos, fecha_nacimiento, correo, carrera_id)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, alumno);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del alumno.");
                }
                alumno.setId(claves.getInt(1));
            }
        }
    }

    @Override
    public void actualizar(Alumno alumno) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = """
                UPDATE alumnos
                SET nombre = ?, apellidos = ?, fecha_nacimiento = ?, correo = ?, carrera_id = ?
                WHERE id = ?
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, alumno);
            consulta.setInt(6, alumno.getId());
            if (consulta.executeUpdate() == 0) {
                throw new SQLException("El alumno ya no existe. Actualiza el listado.");
            }
        }
    }

    private void prepararDatos(PreparedStatement consulta, Alumno alumno) throws SQLException {
        consulta.setString(1, alumno.getNombre());
        consulta.setString(2, alumno.getApellidos());
        consulta.setDate(3, Date.valueOf(alumno.getFechaNacimiento()));
        consulta.setString(4, alumno.getCorreo());
        consulta.setInt(5, alumno.getCarrera().getId());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM alumnos WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar el alumno porque tiene inscripciones, pagos o una cuenta de usuario relacionados.", e);
            }
            throw e;
        }
    }
}
