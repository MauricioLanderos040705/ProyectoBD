package com.escuela.model;

public class Materia {

    private int id;
    private final String nombre;
    private final int creditos;
    private final Departamento departamento;

    public Materia(int id, String nombre, int creditos, Departamento departamento) {
        this.id = id;
        this.nombre = nombre;
        this.creditos = creditos;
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

    public int getCreditos() {
        return creditos;
    }

    public Departamento getDepartamento() {
        return departamento;
    }

    @Override
    public String toString() {
        return nombre + " (#" + id + ")";
    }
}
