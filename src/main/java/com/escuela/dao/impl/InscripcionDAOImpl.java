package com.escuela.dao.impl;

import com.escuela.dao.InscripcionDAO;
import com.escuela.model.Alumno;
import com.escuela.model.Carrera;
import com.escuela.model.Inscripcion;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class InscripcionDAOImpl implements InscripcionDAO {

    @Override
    public List<Inscripcion> listar() throws SQLException {
        Sesion.exigirAdministrador();
        return buscar("");
    }

    @Override
    public List<Inscripcion> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        List<Inscripcion> inscripciones = new ArrayList<>();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT i.id AS inscripcion_id, i.fecha,
                       al.id AS alumno_id, al.nombre AS alumno_nombre, al.apellidos AS alumno_apellidos,
                       al.fecha_nacimiento, al.correo AS alumno_correo,
                       c.id AS carrera_id, c.nombre AS carrera_nombre, c.duracion_semestres,
                       g.id AS grupo_id, g.cupo,
                       m.id AS materia_id, m.nombre AS materia_nombre, m.creditos,
                       dm.id AS materia_departamento_id, dm.nombre AS materia_departamento_nombre,
                       p.id AS profesor_id, p.nombre AS profesor_nombre, p.apellidos, p.correo,
                       dp.id AS profesor_departamento_id, dp.nombre AS profesor_departamento_nombre,
                       pe.id AS periodo_id, pe.nombre AS periodo_nombre, pe.inicio, pe.fin,
                       a.id AS aula_id, a.edificio, a.numero, a.capacidad
                FROM inscripciones i
                JOIN alumnos al ON al.id = i.alumno_id
                JOIN carreras c ON c.id = al.carrera_id
                JOIN grupos g ON g.id = i.grupo_id
                JOIN materias m ON m.id = g.materia_id
                JOIN departamentos dm ON dm.id = m.departamento_id
                JOIN profesores p ON p.id = g.profesor_id
                JOIN departamentos dp ON dp.id = p.departamento_id
                JOIN periodos pe ON pe.id = g.periodo_id
                JOIN aulas a ON a.id = g.aula_id
                WHERE CAST(i.id AS CHAR) = ? OR CAST(g.id AS CHAR) = ?
                   OR CONCAT(al.nombre, ' ', al.apellidos) LIKE ? ESCAPE '!'
                   OR al.correo LIKE ? ESCAPE '!'
                   OR m.nombre LIKE ? ESCAPE '!'
                   OR pe.nombre LIKE ? ESCAPE '!'
                ORDER BY i.fecha DESC, i.id DESC
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, filtro);
            consulta.setString(2, filtro);
            for (int parametro = 3; parametro <= 6; parametro++) {
                consulta.setString(parametro, patron);
            }
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    inscripciones.add(leerInscripcion(resultado));
                }
            }
        }
        return inscripciones;
    }

    @Override
    public void guardar(Inscripcion inscripcion) throws SQLException {
        Sesion.exigirAdministrador();
        guardarCambios(inscripcion, true);
    }

    @Override
    public void actualizar(Inscripcion inscripcion) throws SQLException {
        Sesion.exigirAdministrador();
        guardarCambios(inscripcion, false);
    }

    private void guardarCambios(Inscripcion inscripcion, boolean nueva) throws SQLException {
        if (inscripcion.getAlumno() == null || inscripcion.getGrupo() == null || inscripcion.getFecha() == null) {
            throw new IllegalArgumentException("Selecciona alumno, grupo y fecha.");
        }
        if (inscripcion.getFecha().getYear() < 1000 || inscripcion.getFecha().getYear() > 9999) {
            throw new IllegalArgumentException("La fecha debe tener un año entre 1000 y 9999.");
        }

        try (Connection conexion = ConexionBD.getConexion()) {
            int grupoDestino = inscripcion.getGrupo().getId();
            // Esta lectura termina antes de iniciar la transacción de escritura.
            int grupoAnterior = nueva ? grupoDestino : leerGrupoInscripcion(conexion, inscripcion.getId(), false);
            conexion.setAutoCommit(false);
            try {
                // Se bloquean los dos grupos en el mismo orden para los cambios cruzados.
                if (grupoAnterior < grupoDestino) {
                    bloquearGrupo(conexion, grupoAnterior);
                }
                int cupo = bloquearGrupo(conexion, grupoDestino);
                if (grupoAnterior > grupoDestino) {
                    bloquearGrupo(conexion, grupoAnterior);
                }
                if (!nueva && leerGrupoInscripcion(conexion, inscripcion.getId(), true) != grupoAnterior) {
                    throw new IllegalArgumentException("La inscripción cambió. Actualiza el listado y vuelve a intentar.");
                }

                boolean cambioDeAlumnoOGrupo = nueva || validarCambioConHistorial(conexion, inscripcion);
                if (cambioDeAlumnoOGrupo) {
                    validarPlanCarrera(conexion, inscripcion.getAlumno().getId(), grupoDestino);
                }

                int idExcluido = nueva ? 0 : inscripcion.getId();
                validarDuplicado(conexion, inscripcion, idExcluido);
                validarCupo(conexion, grupoDestino, cupo, idExcluido);
                String sql = "INSERT INTO inscripciones (alumno_id, grupo_id, fecha) VALUES (?, ?, ?)";
                if (!nueva) {
                    sql = "UPDATE inscripciones SET alumno_id = ?, grupo_id = ?, fecha = ? WHERE id = ?";
                }
                int id = inscripcion.getId();
                try (PreparedStatement consulta = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    consulta.setInt(1, inscripcion.getAlumno().getId());
                    consulta.setInt(2, grupoDestino);
                    consulta.setDate(3, Date.valueOf(inscripcion.getFecha()));
                    if (!nueva) {
                        consulta.setInt(4, id);
                    }
                    if (consulta.executeUpdate() == 0) {
                        throw new IllegalArgumentException("La inscripción ya no existe. Actualiza el listado.");
                    }
                    if (nueva) {
                        try (ResultSet claves = consulta.getGeneratedKeys()) {
                            if (!claves.next()) {
                                throw new SQLException("No se pudo recuperar el identificador de la inscripción.");
                            }
                            id = claves.getInt(1);
                        }
                    }
                }
                conexion.commit();
                inscripcion.setId(id);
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

    private boolean validarCambioConHistorial(Connection conexion, Inscripcion inscripcion) throws SQLException {
        // La inscripción ya está bloqueada por esta transacción.
        String sql = """
                SELECT alumno_id, grupo_id,
                       EXISTS(SELECT 1 FROM calificaciones WHERE inscripcion_id = i.id) AS tiene_notas,
                       EXISTS(SELECT 1 FROM asistencias WHERE inscripcion_id = i.id) AS tiene_asistencias
                FROM inscripciones i WHERE id = ?
                """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, inscripcion.getId());
            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    throw new IllegalArgumentException("La inscripción ya no existe. Actualiza el listado.");
                }
                boolean cambio = resultado.getInt("alumno_id") != inscripcion.getAlumno().getId()
                        || resultado.getInt("grupo_id") != inscripcion.getGrupo().getId();
                if (cambio && (resultado.getBoolean("tiene_notas") || resultado.getBoolean("tiene_asistencias"))) {
                    throw new IllegalArgumentException("La inscripción tiene calificaciones o asistencias. Solo puedes corregir la fecha.");
                }
                return cambio;
            }
        }
    }

    private void validarPlanCarrera(Connection conexion, int alumnoId, int grupoId) throws SQLException {
        int carreraId;
        // Se consulta la carrera actual, incluso si el formulario conservaba datos anteriores.
        try (PreparedStatement consulta = conexion.prepareStatement("SELECT carrera_id FROM alumnos WHERE id = ? FOR SHARE")) {
            consulta.setInt(1, alumnoId);
            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    throw new IllegalArgumentException("El alumno ya no existe. Actualiza el listado.");
                }
                carreraId = resultado.getInt("carrera_id");
            }
        }
        String sql = """
                SELECT pe.materia_id
                FROM plan_estudios pe
                JOIN grupos g ON g.materia_id = pe.materia_id
                WHERE pe.carrera_id = ? AND g.id = ?
                FOR SHARE
                """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, carreraId);
            consulta.setInt(2, grupoId);
            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    throw new IllegalArgumentException("La materia del grupo no pertenece al plan de estudios de la carrera del alumno.");
                }
            }
        }
    }

    private int leerGrupoInscripcion(Connection conexion, int id, boolean bloquear) throws SQLException {
        String sql = "SELECT grupo_id FROM inscripciones WHERE id = ?";
        if (bloquear) {
            sql += " FOR UPDATE";
        }
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    throw new IllegalArgumentException("La inscripción ya no existe. Actualiza el listado.");
                }
                return resultado.getInt("grupo_id");
            }
        }
    }

    private int bloquearGrupo(Connection conexion, int id) throws SQLException {
        String sql = "SELECT cupo FROM grupos WHERE id = ? FOR UPDATE";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            try (ResultSet resultado = consulta.executeQuery()) {
                if (!resultado.next()) {
                    throw new IllegalArgumentException("El grupo ya no existe. Actualiza el listado.");
                }
                return resultado.getInt("cupo");
            }
        }
    }

    private void validarDuplicado(Connection conexion, Inscripcion inscripcion, int idExcluido) throws SQLException {
        String sql = "SELECT id FROM inscripciones WHERE alumno_id = ? AND grupo_id = ? AND id <> ?";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, inscripcion.getAlumno().getId());
            consulta.setInt(2, inscripcion.getGrupo().getId());
            consulta.setInt(3, idExcluido);
            try (ResultSet resultado = consulta.executeQuery()) {
                if (resultado.next()) {
                    throw new IllegalArgumentException("El alumno ya está inscrito en ese grupo.");
                }
            }
        }
    }

    private void validarCupo(Connection conexion, int grupoId, int cupo, int idExcluido) throws SQLException {
        String sql = "SELECT COUNT(*) FROM inscripciones WHERE grupo_id = ? AND id <> ?";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, grupoId);
            consulta.setInt(2, idExcluido);
            try (ResultSet resultado = consulta.executeQuery()) {
                resultado.next();
                if (resultado.getInt(1) >= cupo) {
                    throw new IllegalArgumentException("El grupo no tiene cupo disponible.");
                }
            }
        }
    }

    // Se reutiliza en las consultas de calificaciones y asistencias.
    static Inscripcion leerInscripcion(ResultSet resultado) throws SQLException {
        Carrera carrera = new Carrera(resultado.getInt("carrera_id"),
                resultado.getString("carrera_nombre"), resultado.getInt("duracion_semestres"));
        Alumno alumno = new Alumno(resultado.getInt("alumno_id"), resultado.getString("alumno_nombre"),
                resultado.getString("alumno_apellidos"), resultado.getDate("fecha_nacimiento").toLocalDate(),
                resultado.getString("alumno_correo"), carrera);
        return new Inscripcion(resultado.getInt("inscripcion_id"), alumno,
                GrupoDAOImpl.leerGrupo(resultado), resultado.getDate("fecha").toLocalDate());
    }

    @Override
    public void eliminar(int id) throws SQLException {
        Sesion.exigirAdministrador();
        if (id < 1) {
            throw new IllegalArgumentException("Selecciona un registro válido.");
        }
        String sql = "DELETE FROM inscripciones WHERE id = ?";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, id);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El registro ya no existe. Actualiza el listado.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            if (e.getErrorCode() == 1451) {
                throw new IllegalArgumentException("No se puede eliminar la inscripción porque tiene calificaciones o asistencias relacionadas.", e);
            }
            throw e;
        }
    }
}
