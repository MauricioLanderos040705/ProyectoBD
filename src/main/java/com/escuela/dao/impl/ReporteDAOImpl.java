package com.escuela.dao.impl;

import com.escuela.dao.ReporteDAO;
import com.escuela.model.AlumnoGrupo;
import com.escuela.model.FilaBoleta;
import com.escuela.model.PagoPendiente;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReporteDAOImpl implements ReporteDAO {

    @Override
    public List<FilaBoleta> obtenerBoleta(int alumnoId, int periodoId) throws SQLException {
        Sesion.exigirAdministrador();
        if (alumnoId < 1 || periodoId < 1) {
            throw new IllegalArgumentException("Selecciona un alumno y un periodo.");
        }
        String sql = """
                SELECT grupo_id, materia, parcial_1, parcial_2, parcial_3, parcial_4, promedio, estado
                FROM v_boleta_alumno
                WHERE alumno_id = ? AND periodo_id = ?
                ORDER BY materia, grupo_id
                """;
        List<FilaBoleta> filas = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            CalificacionDAOImpl.validarEsquema(conexion);
            consulta.setInt(1, alumnoId);
            consulta.setInt(2, periodoId);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    filas.add(leerBoleta(resultado));
                }
            }
        } catch (SQLException error) {
            if (error.getErrorCode() == 1146 || error.getErrorCode() == 1356) {
                throw new IllegalArgumentException("Faltan las consultas de la base. Revisa su creación con sql/esquema.sql.", error);
            }
            throw error;
        }
        return filas;
    }

    @Override
    public List<AlumnoGrupo> obtenerListaGrupo(int grupoId) throws SQLException {
        Sesion.exigirAdministrador();
        if (grupoId < 1) {
            throw new IllegalArgumentException("Selecciona un grupo.");
        }
        String sql = """
                SELECT i.id AS inscripcion_id, a.id AS alumno_id,
                       CONCAT(a.nombre, ' ', a.apellidos) AS alumno,
                       a.correo, c.nombre AS carrera, i.fecha
                FROM inscripciones i
                JOIN alumnos a ON a.id = i.alumno_id
                JOIN carreras c ON c.id = a.carrera_id
                WHERE i.grupo_id = ?
                ORDER BY a.apellidos, a.nombre, a.id
                """;
        List<AlumnoGrupo> filas = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, grupoId);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    filas.add(new AlumnoGrupo(resultado.getInt("inscripcion_id"), resultado.getInt("alumno_id"),
                            resultado.getString("alumno"), resultado.getString("correo"),
                            resultado.getString("carrera"), resultado.getDate("fecha").toLocalDate()));
                }
            }
        }
        return filas;
    }

    @Override
    public List<PagoPendiente> obtenerPagosPendientes(int alumnoId) throws SQLException {
        Sesion.exigirAdministrador();
        if (alumnoId < 0) {
            throw new IllegalArgumentException("Selecciona un alumno o todos los alumnos.");
        }
        // Cada concepto se aplica una vez a cada alumno. Los pagos se suman antes de unirlos.
        String sql = """
                SELECT a.id AS alumno_id, CONCAT(a.nombre, ' ', a.apellidos) AS alumno,
                       c.id AS concepto_id, c.descripcion AS concepto, c.monto_base,
                       COALESCE(p.pagado, 0) AS pagado,
                       c.monto_base - COALESCE(p.pagado, 0) AS saldo
                FROM alumnos a
                CROSS JOIN conceptos_pago c
                LEFT JOIN (
                    SELECT alumno_id, concepto_id, SUM(monto) AS pagado
                    FROM pagos
                    GROUP BY alumno_id, concepto_id
                ) p ON p.alumno_id = a.id AND p.concepto_id = c.id
                WHERE (? = 0 OR a.id = ?)
                  AND c.monto_base > COALESCE(p.pagado, 0)
                ORDER BY a.apellidos, a.nombre, a.id, c.descripcion, c.id
                """;
        List<PagoPendiente> filas = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, alumnoId);
            consulta.setInt(2, alumnoId);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    filas.add(new PagoPendiente(resultado.getInt("alumno_id"), resultado.getString("alumno"),
                            resultado.getInt("concepto_id"), resultado.getString("concepto"),
                            resultado.getBigDecimal("monto_base"), resultado.getBigDecimal("pagado"),
                            resultado.getBigDecimal("saldo")));
                }
            }
        }
        return filas;
    }

    static FilaBoleta leerBoleta(ResultSet resultado) throws SQLException {
        return new FilaBoleta(resultado.getInt("grupo_id"), resultado.getString("materia"),
                resultado.getBigDecimal("parcial_1"), resultado.getBigDecimal("parcial_2"),
                resultado.getBigDecimal("parcial_3"), resultado.getBigDecimal("parcial_4"),
                resultado.getBigDecimal("promedio"), resultado.getString("estado"));
    }
}
