package com.escuela.model;

public class Carrera {

    private int id;
    private final String nombre;
    private final int duracionSemestres;

    // Mantiene las consultas que solo necesitan identificar una carrera.
    public Carrera(int id, String nombre) {
        this(id, nombre, 0);
    }

    public Carrera(int id, String nombre, int duracionSemestres) {
        this.id = id;
        this.nombre = nombre;
        this.duracionSemestres = duracionSemestres;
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

    public int getDuracionSemestres() {
        return duracionSemestres;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
