package com.escuela.dao.impl;

import com.escuela.dao.CarreraDAO;
import com.escuela.model.Carrera;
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

public class CarreraDAOImpl implements CarreraDAO {

    @Override
    public List<Carrera> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Carrera> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Carrera> carreras = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT id, nombre, duracion_semestres
                FROM carreras
                WHERE nombre LIKE ? ESCAPE '!'
                ORDER BY nombre, id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    carreras.add(new Carrera(resultado.getInt("id"), resultado.getString("nombre"),
                            resultado.getInt("duracion_semestres")));
                }
            }
        }
        return carreras;
    }

    @Override
    public void guardar(Carrera carrera) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = "INSERT INTO carreras (nombre, duracion_semestres) VALUES (?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            consulta.setString(1, carrera.getNombre());
            consulta.setInt(2, carrera.getDuracionSemestres());
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador de la carrera.");
                }
                carrera.setId(claves.getInt(1));
            }
        }
    }

    @Override
    public void actualizar(Carrera carrera) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = "UPDATE carreras SET nombre = ?, duracion_semestres = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, carrera.getNombre());
            consulta.setInt(2, carrera.getDuracionSemestres());
            consulta.setInt(3, carrera.getId());
            if (consulta.executeUpdate() == 0) {
                throw new SQLException("La carrera ya no existe. Actualiza el listado.");
            }
        }
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM carreras WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar la carrera porque tiene alumnos o materias en su plan de estudios.", e);
            }
            throw e;
        }
    }
}
