package com.escuela.dao.impl;

import com.escuela.dao.PeriodoDAO;
import com.escuela.model.Periodo;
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

public class PeriodoDAOImpl implements PeriodoDAO {

    @Override
    public List<Periodo> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Periodo> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Periodo> periodos = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT id, nombre, inicio, fin
                FROM periodos
                WHERE CAST(id AS CHAR) = ? OR nombre LIKE ? ESCAPE '!'
                   OR CAST(inicio AS CHAR) LIKE ? ESCAPE '!' OR CAST(fin AS CHAR) LIKE ? ESCAPE '!'
                ORDER BY inicio DESC, id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            for (int parametro = 2; parametro <= 4; parametro++) {
                consulta.setString(parametro, patron);
            }
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    periodos.add(new Periodo(resultado.getInt("id"), resultado.getString("nombre"),
                            resultado.getDate("inicio").toLocalDate(), resultado.getDate("fin").toLocalDate()));
                }
            }
        }
        return periodos;
    }

    @Override
    public void guardar(Periodo periodo) throws SQLException {
        Sesion.exigirAdministrador();
        validar(periodo);
        String sql = "INSERT INTO periodos (nombre, inicio, fin) VALUES (?, ?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, periodo);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del registro.");
                }
                periodo.setId(claves.getInt(1));
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe un periodo con ese nombre.", e);
            }
            throw e;
        }
    }

    @Override
    public void actualizar(Periodo periodo) throws SQLException {
        Sesion.exigirAdministrador();
        validar(periodo);
        String sql = "UPDATE periodos SET nombre = ?, inicio = ?, fin = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, periodo);
            consulta.setInt(4, periodo.getId());
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("Ya existe un periodo con ese nombre.", e);
            }
            throw e;
        }
    }

    private void validar(Periodo periodo) {
        String nombre = periodo.getNombre();
        if (nombre == null || nombre.isBlank() || nombre.length() > 80) {
            throw new IllegalArgumentException("Escribe un nombre de hasta 80 caracteres.");
        }
        if (periodo.getInicio() == null || periodo.getFin() == null
                || periodo.getInicio().getYear() < 1000 || periodo.getInicio().getYear() > 9999
                || periodo.getFin().getYear() < 1000 || periodo.getFin().getYear() > 9999) {
            throw new IllegalArgumentException("Selecciona fechas con años entre 1000 y 9999.");
        }
        if (periodo.getFin().isBefore(periodo.getInicio())) {
            throw new IllegalArgumentException("La fecha final debe ser igual o posterior a la inicial.");
        }
    }

    private void prepararDatos(PreparedStatement consulta, Periodo periodo) throws SQLException {
        consulta.setString(1, periodo.getNombre());
        consulta.setDate(2, Date.valueOf(periodo.getInicio()));
        consulta.setDate(3, Date.valueOf(periodo.getFin()));
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM periodos WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar el periodo porque tiene grupos relacionados.", e);
            }
            throw e;
        }
    }
}
