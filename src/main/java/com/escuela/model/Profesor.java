package com.escuela.model;

public class Profesor {

    private int id;
    private final String nombre;
    private final String apellidos;
    private final String correo;
    private final Departamento departamento;

    public Profesor(int id, String nombre, String apellidos, String correo, Departamento departamento) {
        this.id = id;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.correo = correo;
        this.departamento = departamento;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getCorreo() {
        return correo;
    }

    public Departamento getDepartamento() {
        return departamento;
    }

    @Override
    public String toString() {
        return nombre + " " + apellidos + " (#" + id + ")";
    }
}
