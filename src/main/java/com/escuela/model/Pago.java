package com.escuela.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Pago {

    private int id;
    private final Alumno alumno;
    private final ConceptoPago concepto;
    private final BigDecimal monto;
    private final LocalDate fecha;

    public Pago(int id, Alumno alumno, ConceptoPago concepto, BigDecimal monto, LocalDate fecha) {
        this.id = id;
        this.alumno = alumno;
        this.concepto = concepto;
        this.monto = monto;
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

    public ConceptoPago getConcepto() {
        return concepto;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public LocalDate getFecha() {
        return fecha;
    }
}
