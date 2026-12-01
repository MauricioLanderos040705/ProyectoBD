package com.escuela.model;

import java.time.LocalDate;

public class Alumno {

    private int id;
    private final String nombre;
    private final String apellidos;
    private final LocalDate fechaNacimiento;
    private final String correo;
    private final Carrera carrera;

    public Alumno(int id, String nombre, String apellidos, LocalDate fechaNacimiento,
                  String correo, Carrera carrera) {
        this.id = id;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.fechaNacimiento = fechaNacimiento;
        this.correo = correo;
        this.carrera = carrera;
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

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public String getCorreo() {
        return correo;
    }

    public Carrera getCarrera() {
        return carrera;
    }

    @Override
    public String toString() {
        return nombre + " " + apellidos + " (#" + id + ")";
    }
}
