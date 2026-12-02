package com.escuela.service;

import com.escuela.dao.UsuarioDAO;
import com.escuela.dao.impl.UsuarioDAOImpl;
import com.escuela.model.Usuario;
import com.escuela.util.Claves;
import com.escuela.util.Sesion;
import java.sql.SQLException;

public class AutenticacionService {

    private final UsuarioDAO usuarioDAO = new UsuarioDAOImpl();

    public boolean hayUsuarios() throws SQLException {
        return usuarioDAO.hayUsuarios();
    }

    public void crearPrimerAdministrador(String clave) throws SQLException {
        usuarioDAO.crearPrimerAdministrador(Claves.generarHash(clave));
    }

    public Usuario autenticar(String nombre, String clave) throws SQLException {
        if (nombre == null || nombre.isBlank() || nombre.trim().length() > 40
                || clave == null || clave.isEmpty() || clave.length() > 128) {
            throw new IllegalArgumentException("Usuario o contraseña incorrectos.");
        }
        Usuario usuario = usuarioDAO.autenticar(nombre.trim(), clave);
        if (usuario == null) {
            throw new IllegalArgumentException("Usuario o contraseña incorrectos.");
        }
        return usuario;
    }

    public void crearCuentaAlumno(int alumnoId, String clave) throws SQLException {
        Sesion.exigirAdministrador();
        if (alumnoId < 1) {
            throw new IllegalArgumentException("Selecciona un alumno.");
        }
        usuarioDAO.guardarAlumno(alumnoId, Claves.generarHash(clave));
    }

    public void restablecerContrasena(int usuarioId, String clave) throws SQLException {
        Sesion.exigirAdministrador();
        usuarioDAO.restablecerContrasena(usuarioId, Claves.generarHash(clave));
    }
}
