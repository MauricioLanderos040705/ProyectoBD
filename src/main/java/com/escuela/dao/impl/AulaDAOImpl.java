package com.escuela.dao.impl;

import com.escuela.dao.AulaDAO;
import com.escuela.model.Aula;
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

public class AulaDAOImpl implements AulaDAO {

    @Override
    public List<Aula> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Aula> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Aula> aulas = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT id, edificio, numero, capacidad
                FROM aulas
                WHERE CAST(id AS CHAR) = ?
                   OR edificio LIKE ? ESCAPE '!' OR numero LIKE ? ESCAPE '!'
                   OR CONCAT(edificio, '-', numero) LIKE ? ESCAPE '!'
                ORDER BY edificio, numero, id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            for (int parametro = 2; parametro <= 4; parametro++) {
                consulta.setString(parametro, patron);
            }
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    aulas.add(new Aula(resultado.getInt("id"), resultado.getString("edificio"),
                            resultado.getString("numero"), resultado.getInt("capacidad")));
                }
            }
        }
        return aulas;
    }

    @Override
    public void guardar(Aula aula) throws SQLException {
        Sesion.exigirAdministrador();
        validar(aula);
        String sql = "INSERT INTO aulas (edificio, numero, capacidad) VALUES (?, ?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, aula);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del aula.");
                }
                aula.setId(claves.getInt(1));
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe un aula con ese edificio y número.", e);
            }
            throw e;
        }
    }

    @Override
    public void actualizar(Aula aula) throws SQLException {
        Sesion.exigirAdministrador();
        validar(aula);
        try (Connection conexion = ConexionBD.getConexion()) {
            conexion.setAutoCommit(false);
            try {
                // El DAO de grupos bloquea esta misma aula al validar sus cupos.
                try (PreparedStatement consulta = conexion.prepareStatement(
                        "SELECT id FROM aulas WHERE id = ? FOR UPDATE")) {
                    consulta.setInt(1, aula.getId());
                    try (ResultSet resultado = consulta.executeQuery()) {
                        if (!resultado.next()) {
                            throw new IllegalArgumentException("El aula ya no existe. Actualiza el listado.");
                        }
                    }
                }
                try (PreparedStatement consulta = conexion.prepareStatement(
                        "SELECT COALESCE(MAX(cupo), 0) FROM grupos WHERE aula_id = ?")) {
                    consulta.setInt(1, aula.getId());
                    try (ResultSet resultado = consulta.executeQuery()) {
                        resultado.next();
                        if (aula.getCapacidad() < resultado.getInt(1)) {
                            throw new IllegalArgumentException(
                                    "La capacidad no puede ser menor que el cupo de un grupo asignado.");
                        }
                    }
                }
                String sql = "UPDATE aulas SET edificio = ?, numero = ?, capacidad = ? WHERE id = ?";
                try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
                    prepararDatos(consulta, aula);
                    consulta.setInt(4, aula.getId());
                    consulta.executeUpdate();
                }
                conexion.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    conexion.rollback();
                } catch (SQLException errorRollback) {
                    e.addSuppressed(errorRollback);
                }
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe un aula con ese edificio y número.", e);
            }
            throw e;
        }
    }

    private void validar(Aula aula) {
        String edificio = aula.getEdificio();
        String numero = aula.getNumero();
        if (edificio == null || edificio.isBlank() || edificio.length() > 60
                || numero == null || numero.isBlank() || numero.length() > 20) {
            throw new IllegalArgumentException("Escribe un edificio de hasta 60 caracteres y un número de hasta 20.");
        }
        if (aula.getCapacidad() < 1 || aula.getCapacidad() > 65535) {
            throw new IllegalArgumentException("La capacidad debe estar entre 1 y 65535.");
        }
    }

    private void prepararDatos(PreparedStatement consulta, Aula aula) throws SQLException {
        consulta.setString(1, aula.getEdificio());
        consulta.setString(2, aula.getNumero());
        consulta.setInt(3, aula.getCapacidad());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM aulas WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar el aula porque tiene grupos relacionados.", e);
            }
            throw e;
        }
    }
}
