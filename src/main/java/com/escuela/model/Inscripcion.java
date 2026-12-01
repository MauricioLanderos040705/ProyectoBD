package com.escuela.model;

import java.time.LocalDate;

public class Inscripcion {

    private int id;
    private final Alumno alumno;
    private final Grupo grupo;
    private final LocalDate fecha;

    public Inscripcion(int id, Alumno alumno, Grupo grupo, LocalDate fecha) {
        this.id = id;
        this.alumno = alumno;
        this.grupo = grupo;
        this.fecha = fecha;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Alumno getAlumno() {
        return alumno;
    }

    public Grupo getGrupo() {
        return grupo;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    @Override
    public String toString() {
        return "Inscripción " + id + " - " + alumno.getNombre() + " " + alumno.getApellidos()
                + " / Grupo " + grupo.getId();
    }
}
