package com.escuela.model;

import java.time.LocalDate;

public class Periodo {

    private final int id;
    private final String nombre;
    private final LocalDate inicio;
    private final LocalDate fin;

    public Periodo(int id, String nombre, LocalDate inicio, LocalDate fin) {
        this.id = id;
        this.nombre = nombre;
        this.inicio = inicio;
        this.fin = fin;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public LocalDate getInicio() {
        return inicio;
    }

    public LocalDate getFin() {
        return fin;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
