package com.escuela.dao.impl;

import com.escuela.dao.DepartamentoDAO;
import com.escuela.model.Departamento;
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

public class DepartamentoDAOImpl implements DepartamentoDAO {

    @Override
    public List<Departamento> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Departamento> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Departamento> departamentos = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT id, nombre
                FROM departamentos
                WHERE CAST(id AS CHAR) = ? OR nombre LIKE ? ESCAPE '!'
                ORDER BY nombre, id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            consulta.setString(2, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    departamentos.add(new Departamento(resultado.getInt("id"), resultado.getString("nombre")));
                }
            }
        }
        return departamentos;
    }

    @Override
    public void guardar(Departamento departamento) throws SQLException {
        Sesion.exigirAdministrador();
        validar(departamento);
        String sql = "INSERT INTO departamentos (nombre) VALUES (?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, departamento);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del registro.");
                }
                departamento.setId(claves.getInt(1));
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe un departamento con ese nombre.", e);
            }
            throw e;
        }
    }

    @Override
    public void actualizar(Departamento departamento) throws SQLException {
        Sesion.exigirAdministrador();
        validar(departamento);
        String sql = "UPDATE departamentos SET nombre = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, departamento);
            consulta.setInt(2, departamento.getId());
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe un departamento con ese nombre.", e);
            }
            throw e;
        }
    }

    private void validar(Departamento departamento) {
        String nombre = departamento.getNombre();
        if (nombre == null || nombre.isBlank() || nombre.length() > 120) {
            throw new IllegalArgumentException("Escribe un nombre de hasta 120 caracteres.");
        }
    }

    private void prepararDatos(PreparedStatement consulta, Departamento departamento) throws SQLException {
        consulta.setString(1, departamento.getNombre());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM departamentos WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar el departamento porque tiene profesores o materias relacionados.", e);
            }
            throw e;
        }
    }
}
