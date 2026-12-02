package com.escuela.dao.impl;

import com.escuela.dao.GrupoDAO;
import com.escuela.model.Aula;
import com.escuela.model.Departamento;
import com.escuela.model.Grupo;
import com.escuela.model.Materia;
import com.escuela.model.Periodo;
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

public class GrupoDAOImpl implements GrupoDAO {

    @Override
    public List<Grupo> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Grupo> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Grupo> grupos = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT g.id AS grupo_id, g.cupo,
                       m.id AS materia_id, m.nombre AS materia_nombre, m.creditos,
                       dm.id AS materia_departamento_id, dm.nombre AS materia_departamento_nombre,
                       p.id AS profesor_id, p.nombre AS profesor_nombre, p.apellidos, p.correo,
                       dp.id AS profesor_departamento_id, dp.nombre AS profesor_departamento_nombre,
                       pe.id AS periodo_id, pe.nombre AS periodo_nombre, pe.inicio, pe.fin,
                       a.id AS aula_id, a.edificio, a.numero, a.capacidad
                FROM grupos g
                JOIN materias m ON m.id = g.materia_id
                JOIN departamentos dm ON dm.id = m.departamento_id
                JOIN profesores p ON p.id = g.profesor_id
                JOIN departamentos dp ON dp.id = p.departamento_id
                JOIN periodos pe ON pe.id = g.periodo_id
                JOIN aulas a ON a.id = g.aula_id
                WHERE CAST(g.id AS CHAR) = ?
                   OR m.nombre LIKE ? ESCAPE '!'
                   OR CONCAT(p.nombre, ' ', p.apellidos) LIKE ? ESCAPE '!'
                   OR pe.nombre LIKE ? ESCAPE '!'
                   OR CONCAT(a.edificio, '-', a.numero) LIKE ? ESCAPE '!'
                ORDER BY pe.inicio DESC, m.nombre, g.id
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            for (int parametro = 2; parametro <= 5; parametro++) {
                consulta.setString(parametro, patron);
            }
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    grupos.add(leerGrupo(resultado));
                }
            }
        }
        return grupos;
    }

    @Override
    public void guardar(Grupo grupo) throws SQLException {
        Sesion.exigirAdministrador();
        guardarCambios(grupo, true);
    }

    @Override
    public void actualizar(Grupo grupo) throws SQLException {
        Sesion.exigirAdministrador();
        guardarCambios(grupo, false);
    }

    private void guardarCambios(Grupo grupo, boolean nuevo) throws SQLException {
        try (Connection conexion = ConexionBD.getConexion()) {
            conexion.setAutoCommit(false);
            try {
                if (!nuevo) {
                    bloquearGrupo(conexion, grupo);
                }
                validarCupo(conexion, grupo, nuevo);
                String sql = """
                        INSERT INTO grupos (materia_id, profesor_id, periodo_id, aula_id, cupo)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                if (!nuevo) {
                    sql = """
                            UPDATE grupos SET materia_id = ?, profesor_id = ?, periodo_id = ?, aula_id = ?, cupo = ?
                            WHERE id = ?
                            """;
                }

                int id = grupo.getId();
                try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    consulta.setInt(1, grupo.getMateria().getId());
                    consulta.setInt(2, grupo.getProfesor().getId());
                    consulta.setInt(3, grupo.getPeriodo().getId());
                    consulta.setInt(4, grupo.getAula().getId());
                    consulta.setInt(5, grupo.getCupo());
                    if (!nuevo) {
                        consulta.setInt(6, grupo.getId());
                    }
                    if (consulta.executeUpdate() == 0) {
                        throw new SQLException("El grupo ya no existe. Actualiza el listado.");
                    }
                    if (nuevo) {
                        try (ResultSet claves = consulta.getGeneratedKeys()) {
                            if (!claves.next()) {
                                throw new SQLException("No se pudo recuperar el identificador del grupo.");
                            }
                            id = claves.getInt(1);
                        }
                    }
                }
                conexion.commit();
                grupo.setId(id);
            } catch (SQLException | RuntimeException e) {
                try {
                    conexion.rollback();
                } catch (SQLException errorRollback) {
                    e.addSuppressed(errorRollback);
                }
                throw e;
            }
        }
    }

    private void bloquearGrupo(Connection conexion, Grupo grupo) throws SQLException {
        boolean cambiaMateriaOPeriodo;
        String sql = "SELECT materia_id, periodo_id FROM grupos WHERE id = ? FOR UPDATE";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, grupo.getId());
            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    throw new SQLException("El grupo ya no existe. Actualiza el listado.");
                }
                cambiaMateriaOPeriodo = resultado.getInt("materia_id") != grupo.getMateria().getId()
                        || resultado.getInt("periodo_id") != grupo.getPeriodo().getId();
            }
        }
        if (cambiaMateriaOPeriodo) {
            // Se consulta después de bloquear el grupo para respetar las inscripciones concurrentes.
            try (PreparedStatement consulta = conexion.prepareStatement("SELECT id FROM inscripciones WHERE grupo_id = ? LIMIT 1")) {
                consulta.setInt(1, grupo.getId());
                try (ResultSet resultado = consulta.executeQuery()) {
                    if (resultado.next()) {
                        throw new IllegalArgumentException("El grupo tiene alumnos inscritos. Conserva su materia y periodo.");
                    }
                }
            }
        }
    }

    private void validarCupo(Connection conexion, Grupo grupo, boolean nuevo) throws SQLException {
        if (grupo.getCupo() < 1 || grupo.getCupo() > 65535) {
            throw new IllegalArgumentException("El cupo debe estar entre 1 y 65535.");
        }
        String sql = "SELECT capacidad FROM aulas WHERE id = ? FOR UPDATE";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, grupo.getAula().getId());
            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    throw new SQLException("El aula ya no existe. Actualiza el listado.");
                }
                if (grupo.getCupo() > resultado.getInt("capacidad")) {
                    throw new IllegalArgumentException("El cupo no puede superar la capacidad del aula.");
                }
            }
        }
        if (!nuevo) {
            try (PreparedStatement consulta = conexion.prepareStatement(
                    "SELECT COUNT(*) FROM inscripciones WHERE grupo_id = ?")) {
                consulta.setInt(1, grupo.getId());
                try (ResultSet resultado = consulta.executeQuery()) {
                    resultado.next();
                    if (grupo.getCupo() < resultado.getInt(1)) {
                        throw new IllegalArgumentException("El cupo no puede ser menor que la cantidad de alumnos inscritos.");
                    }
                }
            }
        }
    }

    // Se reutiliza al consultar grupos desde el DAO de horarios.
    static Grupo leerGrupo(ResultSet resultado) throws SQLException {
        Departamento departamentoMateria = new Departamento(resultado.getInt("materia_departamento_id"),
                resultado.getString("materia_departamento_nombre"));
        Materia materia = new Materia(resultado.getInt("materia_id"), resultado.getString("materia_nombre"),
                resultado.getInt("creditos"), departamentoMateria);
        Departamento departamentoProfesor = new Departamento(resultado.getInt("profesor_departamento_id"),
                resultado.getString("profesor_departamento_nombre"));
        Profesor profesor = new Profesor(resultado.getInt("profesor_id"), resultado.getString("profesor_nombre"),
                resultado.getString("apellidos"), resultado.getString("correo"), departamentoProfesor);
        Periodo periodo = new Periodo(resultado.getInt("periodo_id"), resultado.getString("periodo_nombre"),
                resultado.getDate("inicio").toLocalDate(), resultado.getDate("fin").toLocalDate());
        Aula aula = new Aula(resultado.getInt("aula_id"), resultado.getString("edificio"),
                resultado.getString("numero"), resultado.getInt("capacidad"));
        return new Grupo(resultado.getInt("grupo_id"), materia, profesor, periodo, aula, resultado.getInt("cupo"));
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM grupos WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar el grupo porque tiene inscripciones u horarios relacionados.", e);
            }
            throw e;
        }
    }
}
