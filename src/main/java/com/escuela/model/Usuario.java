package com.escuela.model;

public class Usuario {

    private final int id;
    private final String nombreUsuario;
    private final Rol rol;
    private final Integer alumnoId;
    private final String alumnoNombre;

    public Usuario(int id, String nombreUsuario, Rol rol, Integer alumnoId, String alumnoNombre) {
        this.id = id;
        this.nombreUsuario = nombreUsuario;
        this.rol = rol;
        this.alumnoId = alumnoId;
        this.alumnoNombre = alumnoNombre;
    }

    public int getId() {
        return id;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public Rol getRol() {
        return rol;
    }

    public Integer getAlumnoId() {
        return alumnoId;
    }

    public String getAlumnoNombre() {
        return alumnoNombre;
    }
}
