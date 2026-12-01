package com.escuela.model;

import java.math.BigDecimal;

public class Calificacion {

    private int id;
    private final Inscripcion inscripcion;
    private final int parcial;
    private final BigDecimal nota;

    public Calificacion(int id, Inscripcion inscripcion, int parcial, BigDecimal nota) {
        this.id = id;
        this.inscripcion = inscripcion;
        this.parcial = parcial;
        this.nota = nota;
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

    public int getParcial() {
        return parcial;
    }

    public BigDecimal getNota() {
        return nota;
    }
}
