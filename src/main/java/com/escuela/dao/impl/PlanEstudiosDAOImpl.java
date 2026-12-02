package com.escuela.dao.impl;

import com.escuela.dao.PlanEstudiosDAO;
import com.escuela.model.Carrera;
import com.escuela.model.Departamento;
import com.escuela.model.Materia;
import com.escuela.model.PlanEstudios;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PlanEstudiosDAOImpl implements PlanEstudiosDAO {

    @Override
    public List<PlanEstudios> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<PlanEstudios> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<PlanEstudios> planes = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT c.id AS carrera_id, c.nombre AS carrera_nombre, c.duracion_semestres,
                       m.id AS materia_id, m.nombre AS materia_nombre, m.creditos,
                       d.id AS departamento_id, d.nombre AS departamento_nombre, p.semestre
                FROM plan_estudios p
                JOIN carreras c ON c.id = p.carrera_id
                JOIN materias m ON m.id = p.materia_id
                JOIN departamentos d ON d.id = m.departamento_id
                WHERE c.nombre LIKE ? ESCAPE '!' OR m.nombre LIKE ? ESCAPE '!'
                ORDER BY c.nombre, p.semestre, m.nombre, m.id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, patron);
            consulta.setString(2, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Carrera carrera = new Carrera(resultado.getInt("carrera_id"),
                            resultado.getString("carrera_nombre"), resultado.getInt("duracion_semestres"));
                    Departamento departamento = new Departamento(resultado.getInt("departamento_id"),
                            resultado.getString("departamento_nombre"));
                    Materia materia = new Materia(resultado.getInt("materia_id"),
                            resultado.getString("materia_nombre"), resultado.getInt("creditos"), departamento);
                    planes.add(new PlanEstudios(carrera, materia, resultado.getInt("semestre")));
                }
            }
        }
        return planes;
    }

    @Override
    public void guardar(PlanEstudios plan) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = "INSERT INTO plan_estudios (carrera_id, materia_id, semestre) VALUES (?, ?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, plan);
            consulta.executeUpdate();
        }
    }

    @Override
    public void actualizar(PlanEstudios anterior, PlanEstudios actual) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = """
                UPDATE plan_estudios SET carrera_id = ?, materia_id = ?, semestre = ?
                WHERE carrera_id = ? AND materia_id = ?
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, actual);
            consulta.setInt(4, anterior.getCarrera().getId());
            consulta.setInt(5, anterior.getMateria().getId());
            if (consulta.executeUpdate() == 0) {
                throw new SQLException("La asignación ya no existe. Actualiza el listado.");
            }
        }
    }

    private void prepararDatos(PreparedStatement consulta, PlanEstudios plan) throws SQLException {
        consulta.setInt(1, plan.getCarrera().getId());
        consulta.setInt(2, plan.getMateria().getId());
        consulta.setInt(3, plan.getSemestre());
    }

    @Override
    public void eliminar(int carreraId, int materiaId) throws SQLException {
        Sesion.exigirAdministrador();
        if (carreraId < 1 || materiaId < 1) {
            throw new IllegalArgumentException("Selecciona una asignación del plan de estudios.");
        }
        String sql = "DELETE FROM plan_estudios WHERE carrera_id = ? AND materia_id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, carreraId);
            consulta.setInt(2, materiaId);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        }
    }
}
