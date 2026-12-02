package com.escuela.dao.impl;

import com.escuela.dao.HorarioDAO;
import com.escuela.model.Horario;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

public class HorarioDAOImpl implements HorarioDAO {

    @Override
    public List<Horario> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Horario> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Horario> horarios = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT h.id AS horario_id, h.dia, h.hora_inicio, h.hora_fin,
                       g.id AS grupo_id, g.cupo,
                       m.id AS materia_id, m.nombre AS materia_nombre, m.creditos,
                       dm.id AS materia_departamento_id, dm.nombre AS materia_departamento_nombre,
                       p.id AS profesor_id, p.nombre AS profesor_nombre, p.apellidos, p.correo,
                       dp.id AS profesor_departamento_id, dp.nombre AS profesor_departamento_nombre,
                       pe.id AS periodo_id, pe.nombre AS periodo_nombre, pe.inicio, pe.fin,
                       a.id AS aula_id, a.edificio, a.numero, a.capacidad
                FROM horarios h
                JOIN grupos g ON g.id = h.grupo_id
                JOIN materias m ON m.id = g.materia_id
                JOIN departamentos dm ON dm.id = m.departamento_id
                JOIN profesores p ON p.id = g.profesor_id
                JOIN departamentos dp ON dp.id = p.departamento_id
                JOIN periodos pe ON pe.id = g.periodo_id
                JOIN aulas a ON a.id = g.aula_id
                WHERE CAST(g.id AS CHAR) = ? OR m.nombre LIKE ? ESCAPE '!'
                ORDER BY pe.inicio DESC, g.id, h.dia, h.hora_inicio, h.id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            consulta.setString(2, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    horarios.add(new Horario(resultado.getInt("horario_id"), GrupoDAOImpl.leerGrupo(resultado),
                            resultado.getInt("dia"), resultado.getTime("hora_inicio").toLocalTime(),
                            resultado.getTime("hora_fin").toLocalTime()));
                }
            }
        }
        return horarios;
    }

    @Override
    public void guardar(Horario horario) throws SQLException {
        Sesion.exigirAdministrador();
        validar(horario);
        String sql = "INSERT INTO horarios (grupo_id, dia, hora_inicio, hora_fin) VALUES (?, ?, ?, ?)";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            prepararDatos(consulta, horario);
            consulta.executeUpdate();
            try (ResultSet claves = consulta.getGeneratedKeys()) {
                if (!claves.next()) {
                    throw new SQLException("No se pudo recuperar el identificador del horario.");
                }
                horario.setId(claves.getInt(1));
            }
        }
    }

    @Override
    public void actualizar(Horario horario) throws SQLException {
        Sesion.exigirAdministrador();
        validar(horario);
        String sql = "UPDATE horarios SET grupo_id = ?, dia = ?, hora_inicio = ?, hora_fin = ? WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            prepararDatos(consulta, horario);
            consulta.setInt(5, horario.getId());
            if (consulta.executeUpdate() == 0) {
                throw new SQLException("El horario ya no existe. Actualiza el listado.");
            }
        }
    }

    private void validar(Horario horario) {
        if (horario.getDia() < 1 || horario.getDia() > 7) {
            throw new IllegalArgumentException("Selecciona un día de lunes a domingo.");
        }
        if (horario.getHoraInicio() == null || horario.getHoraFin() == null
                || !horario.getHoraFin().isAfter(horario.getHoraInicio())) {
            throw new IllegalArgumentException("La hora final debe ser posterior a la inicial.");
        }
        if (horario.getHoraInicio().getNano() != 0 || horario.getHoraFin().getNano() != 0) {
            throw new IllegalArgumentException("Escribe horas con formato HH:mm o HH:mm:ss.");
        }
    }

    private void prepararDatos(PreparedStatement consulta, Horario horario) throws SQLException {
        consulta.setInt(1, horario.getGrupo().getId());
        consulta.setInt(2, horario.getDia());
        consulta.setTime(3, Time.valueOf(horario.getHoraInicio()));
        consulta.setTime(4, Time.valueOf(horario.getHoraFin()));
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM horarios WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        }
    }
}
