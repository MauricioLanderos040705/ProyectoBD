package com.escuela.model;

public class MateriaCargada {

    private final Inscripcion inscripcion;
    private final FilaBoleta calificaciones;

    public MateriaCargada(Inscripcion inscripcion, FilaBoleta calificaciones) {
        this.inscripcion = inscripcion;
        this.calificaciones = calificaciones;
    }

    public Inscripcion getInscripcion() {
        return inscripcion;
    }

    public FilaBoleta getCalificaciones() {
        return calificaciones;
    }
}
