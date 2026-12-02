package com.escuela.dao;

import com.escuela.model.Usuario;
import java.sql.SQLException;
import java.util.List;

public interface UsuarioDAO {

    boolean hayUsuarios() throws SQLException;

    Usuario autenticar(String nombreUsuario, String clave) throws SQLException;

    void crearPrimerAdministrador(String passwordHash) throws SQLException;

    List<Usuario> buscar(String texto) throws SQLException;

    void guardarAlumno(int alumnoId, String passwordHash) throws SQLException;

    void restablecerContrasena(int usuarioId, String passwordHash) throws SQLException;

    void eliminar(int usuarioId) throws SQLException;
}
