package com.escuela.dao.impl;

import com.escuela.dao.MateriaDAO;
import com.escuela.model.Departamento;
import com.escuela.model.Materia;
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

public class MateriaDAOImpl implements MateriaDAO {

    @Override
    public List<Materia> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Materia> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Materia> materias = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT m.id, m.nombre, m.creditos, d.id AS departamento_id, d.nombre AS departamento_nombre
                FROM materias m
                JOIN departamentos d ON d.id = m.departamento_id
                WHERE m.nombre LIKE ? ESCAPE '!' OR d.nombre LIKE ? ESCAPE '!'
                ORDER BY m.nombre, m.id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, patron);
            consulta.setString(2, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Departamento departamento = new Departamento(resultado.getInt("departamento_id"),
                            resultado.getString("departamento_nombre"));
                    materias.add(new Materia(resultado.getInt("id"), resultado.getString("nombre"),
                            resultado.getInt("creditos"), departamento));
                }
            }
        }
        return materias;
    }

    @Override
    public void guardar(Materia materia) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = "INSERT INTO materias (nombre, creditos, departamento_id) VALUES (?, ?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, materia);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador de la materia.");
                }
                materia.setId(claves.getInt(1));
            }
        }
    }

    @Override
    public void actualizar(Materia materia) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = "UPDATE materias SET nombre = ?, creditos = ?, departamento_id = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, materia);
            consulta.setInt(4, materia.getId());
            if (consulta.executeUpdate() == 0) {
                throw new SQLException("La materia ya no existe. Actualiza el listado.");
            }
        }
    }

    private void prepararDatos(PreparedStatement consulta, Materia materia) throws SQLException {
        consulta.setString(1, materia.getNombre());
        consulta.setInt(2, materia.getCreditos());
        consulta.setInt(3, materia.getDepartamento().getId());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM materias WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar la materia porque tiene grupos o asignaciones en planes de estudio.", e);
            }
            throw e;
        }
    }
}
