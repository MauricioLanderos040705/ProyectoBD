package com.escuela.dao.impl;

import com.escuela.dao.PortalAlumnoDAO;
import com.escuela.model.Alumno;
import com.escuela.model.Carrera;
import com.escuela.model.Departamento;
import com.escuela.model.Grupo;
import com.escuela.model.Horario;
import com.escuela.model.Inscripcion;
import com.escuela.model.Materia;
import com.escuela.model.MateriaCargada;
import com.escuela.model.PlanEstudios;
import com.escuela.model.PortalAlumno;
import com.escuela.model.Profesor;
import com.escuela.model.Usuario;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PortalAlumnoDAOImpl implements PortalAlumnoDAO {

    @Override
    public PortalAlumno obtenerDatos() throws SQLException {
        Sesion.exigirAlumno();
        Usuario usuario = Sesion.getUsuario();
        try (Connection conexion = ConexionBD.getConexion()) {
            conexion.setReadOnly(true);
            conexion.setAutoCommit(false);
            try {
                Alumno alumno = leerAlumno(conexion, usuario);
                CalificacionDAOImpl.validarEsquema(conexion);
                int carreraId = alumno.getCarrera().getId();
                PortalAlumno datos = new PortalAlumno(alumno,
                        leerMaterias(conexion, alumno.getCarrera()),
                        leerProfesores(conexion, carreraId),
                        leerGrupos(conexion, carreraId),
                        leerHorarios(conexion, carreraId),
                        leerCargadas(conexion, alumno));
                conexion.commit();
                return datos;
            } catch (SQLException | RuntimeException error) {
                try {
                    conexion.rollback();
                } catch (SQLException falloRollback) {
                    error.addSuppressed(falloRollback);
                }
                if (error instanceof SQLException sql
                        && (sql.getErrorCode() == 1146 || sql.getErrorCode() == 1356)) {
                    throw new IllegalArgumentException("La base está incompleta. Revisa su creación con sql/esquema.sql y vuelve a actualizar.", error);
                }
                throw error;
            }
        }
    }

    private Alumno leerAlumno(Connection conexion, Usuario usuario) throws SQLException {
        String sql = """
                SELECT a.id, a.nombre, a.apellidos, a.fecha_nacimiento, a.correo,
                       c.id AS carrera_id, c.nombre AS carrera_nombre, c.duracion_semestres
                FROM alumnos a
                JOIN carreras c ON c.id = a.carrera_id
                JOIN usuarios u ON u.alumno_id = a.id
                WHERE a.id = ? AND u.id = ? AND u.rol = 'ALUMNO'
                """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, usuario.getAlumnoId());
            consulta.setInt(2, usuario.getId());
            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    throw new SecurityException("La cuenta de alumno ya no está disponible. Cierra sesión y vuelve a entrar.");
                }
                Carrera carrera = new Carrera(resultado.getInt("carrera_id"), resultado.getString("carrera_nombre"),
                        resultado.getInt("duracion_semestres"));
                return new Alumno(resultado.getInt("id"), resultado.getString("nombre"), resultado.getString("apellidos"),
                        resultado.getDate("fecha_nacimiento").toLocalDate(), resultado.getString("correo"), carrera);
            }
        }
    }

    private List<PlanEstudios> leerMaterias(Connection conexion, Carrera carrera) throws SQLException {
        String sql = "SELECT * FROM v_materias_carrera WHERE carrera_id = ? ORDER BY semestre, materia_nombre, materia_id";
        List<PlanEstudios> filas = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, carrera.getId());
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Departamento departamento = new Departamento(resultado.getInt("departamento_id"),
                            resultado.getString("departamento_nombre"));
                    Materia materia = new Materia(resultado.getInt("materia_id"), resultado.getString("materia_nombre"),
                            resultado.getInt("creditos"), departamento);
                    filas.add(new PlanEstudios(carrera, materia, resultado.getInt("semestre")));
                }
            }
        }
        return filas;
    }

    private List<Profesor> leerProfesores(Connection conexion, int carreraId) throws SQLException {
        String sql = """
                SELECT DISTINCT profesor_id, profesor_nombre, apellidos, correo,
                                profesor_departamento_id, profesor_departamento_nombre
                FROM v_grupos_carrera
                WHERE carrera_id = ?
                ORDER BY apellidos, profesor_nombre, profesor_id
                """;
        List<Profesor> filas = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, carreraId);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Departamento departamento = new Departamento(resultado.getInt("profesor_departamento_id"),
                            resultado.getString("profesor_departamento_nombre"));
                    filas.add(new Profesor(resultado.getInt("profesor_id"), resultado.getString("profesor_nombre"),
                            resultado.getString("apellidos"), resultado.getString("correo"), departamento));
                }
            }
        }
        return filas;
    }

    private List<Grupo> leerGrupos(Connection conexion, int carreraId) throws SQLException {
        String sql = "SELECT * FROM v_grupos_carrera WHERE carrera_id = ? ORDER BY inicio DESC, materia_nombre, grupo_id";
        List<Grupo> filas = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, carreraId);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    filas.add(GrupoDAOImpl.leerGrupo(resultado));
                }
            }
        }
        return filas;
    }

    private List<Horario> leerHorarios(Connection conexion, int carreraId) throws SQLException {
        String sql = """
                SELECT g.*, h.id AS horario_id, h.dia, h.hora_inicio, h.hora_fin
                FROM v_grupos_carrera g
                JOIN horarios h ON h.grupo_id = g.grupo_id
                WHERE g.carrera_id = ?
                ORDER BY g.inicio DESC, h.dia, h.hora_inicio, g.grupo_id, h.id
                """;
        List<Horario> filas = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, carreraId);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    filas.add(new Horario(resultado.getInt("horario_id"), GrupoDAOImpl.leerGrupo(resultado),
                            resultado.getInt("dia"), resultado.getTime("hora_inicio").toLocalTime(),
                            resultado.getTime("hora_fin").toLocalTime()));
                }
            }
        }
        return filas;
    }

    private List<MateriaCargada> leerCargadas(Connection conexion, Alumno alumno) throws SQLException {
        String sql = """
                SELECT g.*, b.inscripcion_id, b.fecha_inscripcion, b.materia,
                       b.parcial_1, b.parcial_2, b.parcial_3, b.parcial_4, b.promedio, b.estado
                FROM v_boleta_alumno b
                JOIN v_grupos_carrera g ON g.grupo_id = b.grupo_id AND g.carrera_id = b.carrera_id
                WHERE b.alumno_id = ? AND b.carrera_id = ?
                ORDER BY g.inicio DESC, g.materia_nombre, g.grupo_id
                """;
        List<MateriaCargada> filas = new ArrayList<>();
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, alumno.getId());
            consulta.setInt(2, alumno.getCarrera().getId());
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Inscripcion inscripcion = new Inscripcion(resultado.getInt("inscripcion_id"), alumno,
                            GrupoDAOImpl.leerGrupo(resultado), resultado.getDate("fecha_inscripcion").toLocalDate());
                    filas.add(new MateriaCargada(inscripcion, ReporteDAOImpl.leerBoleta(resultado)));
                }
            }
        }
        return filas;
    }
}
