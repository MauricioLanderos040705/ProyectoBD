package com.escuela.dao.impl;

import com.escuela.dao.ProfesorDAO;
import com.escuela.model.Departamento;
import com.escuela.model.Profesor;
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

public class ProfesorDAOImpl implements ProfesorDAO {

    @Override
    public List<Profesor> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Profesor> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Profesor> profesores = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        // Los signos de porcentaje y guion bajo se buscan como texto literal.
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT p.id, p.nombre, p.apellidos, p.correo,
                       d.id AS departamento_id, d.nombre AS departamento_nombre
                FROM profesores p
                JOIN departamentos d ON d.id = p.departamento_id
                WHERE CONCAT(p.nombre, ' ', p.apellidos) LIKE ? ESCAPE '!'
                   OR p.correo LIKE ? ESCAPE '!'
                ORDER BY p.apellidos, p.nombre, p.id
                """;

        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, patron);
            consulta.setString(2, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Departamento departamento = new Departamento(resultado.getInt("departamento_id"),
                            resultado.getString("departamento_nombre"));
                    profesores.add(new Profesor(resultado.getInt("id"), resultado.getString("nombre"),
                            resultado.getString("apellidos"), resultado.getString("correo"), departamento));
                }
            }
        }
        return profesores;
    }

    @Override
    public void guardar(Profesor profesor) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = """
                INSERT INTO profesores (nombre, apellidos, correo, departamento_id)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, profesor);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del profesor.");
                }
                profesor.setId(claves.getInt(1));
            }
        }
    }

    @Override
    public void actualizar(Profesor profesor) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = """
                UPDATE profesores
                SET nombre = ?, apellidos = ?, correo = ?, departamento_id = ?
                WHERE id = ?
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, profesor);
            consulta.setInt(5, profesor.getId());
            if (consulta.executeUpdate() == 0) {
                throw new SQLException("El profesor ya no existe. Actualiza el listado.");
            }
        }
    }

    private void prepararDatos(PreparedStatement consulta, Profesor profesor) throws SQLException {
        consulta.setString(1, profesor.getNombre());
        consulta.setString(2, profesor.getApellidos());
        consulta.setString(3, profesor.getCorreo());
        consulta.setInt(4, profesor.getDepartamento().getId());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM profesores WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar el profesor porque tiene grupos asignados.", e);
            }
            throw e;
        }
    }
}
