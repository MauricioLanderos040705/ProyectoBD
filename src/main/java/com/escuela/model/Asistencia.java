package com.escuela.model;

import java.time.LocalDate;

public class Asistencia {

    private int id;
    private final Inscripcion inscripcion;
    private final LocalDate fecha;
    private final boolean presente;

    public Asistencia(int id, Inscripcion inscripcion, LocalDate fecha, boolean presente) {
        this.id = id;
        this.inscripcion = inscripcion;
        this.fecha = fecha;
        this.presente = presente;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Inscripcion getInscripcion() {
        return inscripcion;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public boolean isPresente() {
        return presente;
    }
}
