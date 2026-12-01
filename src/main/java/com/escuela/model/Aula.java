package com.escuela.model;

public class Aula {

    private int id;
    private final String edificio;
    private final String numero;
    private final int capacidad;

    public Aula(int id, String edificio, String numero, int capacidad) {
        this.id = id;
        this.edificio = edificio;
        this.numero = numero;
        this.capacidad = capacidad;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getEdificio() {
        return edificio;
    }

    public String getNumero() {
        return numero;
    }

    public int getCapacidad() {
        return capacidad;
    }

    @Override
    public String toString() {
        return edificio + "-" + numero + " (capacidad " + capacidad + ")";
    }
}
