package com.escuela.util;

import com.escuela.model.Rol;
import com.escuela.model.Usuario;

public final class Sesion {

    private static Usuario usuario;
    private static long version;

    private Sesion() {
    }

    public static synchronized void iniciar(Usuario autenticado) {
        if (autenticado == null) {
            throw new IllegalArgumentException("Se requiere un usuario autenticado.");
        }
        usuario = autenticado;
        version++;
    }

    public static synchronized void cerrar() {
        usuario = null;
        version++;
    }

    public static synchronized Usuario getUsuario() {
        return usuario;
    }

    public static synchronized long getVersion() {
        return version;
    }

    public static synchronized void exigirAdministrador() {
        if (usuario == null || usuario.getRol() != Rol.ADMIN) {
            throw new SecurityException("Se requiere una sesión de administrador.");
        }
    }

    public static synchronized void exigirAlumno() {
        if (usuario == null || usuario.getRol() != Rol.ALUMNO || usuario.getAlumnoId() == null) {
            throw new SecurityException("Se requiere una sesión de alumno.");
        }
    }
}
