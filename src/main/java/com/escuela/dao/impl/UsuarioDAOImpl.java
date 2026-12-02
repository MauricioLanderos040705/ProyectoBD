package com.escuela.dao.impl;

import com.escuela.dao.UsuarioDAO;
import com.escuela.model.Rol;
import com.escuela.model.Usuario;
import com.escuela.util.Claves;
import com.escuela.util.ConexionBD;
import com.escuela.util.Sesion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDAOImpl implements UsuarioDAO {

    @Override
    public boolean hayUsuarios() throws SQLException {
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement("SELECT EXISTS(SELECT 1 FROM usuarios)");
             ResultSet resultado = consulta.executeQuery()) {
            resultado.next();
            return resultado.getBoolean(1);
        } catch (SQLException e) {
            if (e.getErrorCode() == 1146) {
                throw new IllegalArgumentException("Falta la tabla de usuarios. Crea la base completa con sql/esquema.sql y pulsa Actualizar conexión.", e);
            }
            throw e;
        }
    }

    @Override
    public Usuario autenticar(String nombreUsuario, String clave) throws SQLException {
        String sql = """
                SELECT u.id, u.nombre_usuario, u.password_hash, u.rol, u.alumno_id,
                       CONCAT(a.nombre, ' ', a.apellidos) AS alumno_nombre
                FROM usuarios u
                LEFT JOIN alumnos a ON a.id = u.alumno_id
                WHERE u.nombre_usuario = ?
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, nombreUsuario);
            try (ResultSet resultado = consulta.executeQuery()) {
                if (resultado.next() && Claves.verificar(clave, resultado.getString("password_hash"))) {
                    return leerUsuario(resultado);
                }
            }
        }
        return null;
    }

    @Override
    public void crearPrimerAdministrador(String passwordHash) throws SQLException {
        String sql = """
                INSERT INTO usuarios (nombre_usuario, password_hash, rol, alumno_id)
                SELECT 'admin', ?, 'ADMIN', NULL
                WHERE NOT EXISTS (SELECT 1 FROM usuarios)
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, passwordHash);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("El administrador ya fue creado. Inicia sesión.");
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062 || e.getErrorCode() == 1213) {
                throw new IllegalArgumentException("El administrador ya fue creado. Inicia sesión.", e);
            }
            throw e;
        }
    }

    @Override
    public List<Usuario> buscar(String texto) throws SQLException {
        Sesion.exigirAdministrador();
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        String sql = """
                SELECT u.id, u.nombre_usuario, u.rol, u.alumno_id,
                       CONCAT(a.nombre, ' ', a.apellidos) AS alumno_nombre
                FROM usuarios u
                JOIN alumnos a ON a.id = u.alumno_id
                WHERE u.rol = 'ALUMNO'
                  AND (u.nombre_usuario LIKE ? ESCAPE '!'
                       OR CONCAT(a.nombre, ' ', a.apellidos) LIKE ? ESCAPE '!')
                ORDER BY a.apellidos, a.nombre, a.id
                """;
        List<Usuario> usuarios = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, patron);
            consulta.setString(2, patron);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    usuarios.add(leerUsuario(resultado));
                }
            }
        }
        return usuarios;
    }

    @Override
    public void guardarAlumno(int alumnoId, String passwordHash) throws SQLException {
        Sesion.exigirAdministrador();
        if (alumnoId < 1) {
            throw new IllegalArgumentException("Selecciona un alumno.");
        }
        String sql = """
                INSERT INTO usuarios (nombre_usuario, password_hash, rol, alumno_id)
                VALUES (?, ?, 'ALUMNO', ?)
                """;
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, String.valueOf(alumnoId));
            consulta.setString(2, passwordHash);
            consulta.setInt(3, alumnoId);
            consulta.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new IllegalArgumentException("El alumno ya tiene una cuenta.", e);
            }
            if (e.getErrorCode() == 1452) {
                throw new IllegalArgumentException("El alumno ya no existe. Actualiza el listado.", e);
            }
            throw e;
        }
    }

    @Override
    public void restablecerContrasena(int usuarioId, String passwordHash) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = "UPDATE usuarios SET password_hash = ? WHERE id = ? AND rol = 'ALUMNO'";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, passwordHash);
            consulta.setInt(2, usuarioId);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("La cuenta de alumno ya no existe. Actualiza el listado.");
            }
        }
    }

    @Override
    public void eliminar(int usuarioId) throws SQLException {
        Sesion.exigirAdministrador();
        String sql = "DELETE FROM usuarios WHERE id = ? AND rol = 'ALUMNO'";
        try (Connection conexion = ConexionBD.getConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setInt(1, usuarioId);
            if (consulta.executeUpdate() == 0) {
                throw new IllegalArgumentException("La cuenta no existe o no es una cuenta de alumno.");
            }
        }
    }

    private Usuario leerUsuario(ResultSet resultado) throws SQLException {
        return new Usuario(resultado.getInt("id"), resultado.getString("nombre_usuario"),
                Rol.valueOf(resultado.getString("rol")), resultado.getObject("alumno_id", Integer.class),
                resultado.getString("alumno_nombre"));
    }
}
