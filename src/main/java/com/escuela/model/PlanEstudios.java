package com.escuela.model;

public class PlanEstudios {

    private final Carrera carrera;
    private final Materia materia;
    private final int semestre;

    public PlanEstudios(Carrera carrera, Materia materia, int semestre) {
        this.carrera = carrera;
        this.materia = materia;
        this.semestre = semestre;
    }

    public Carrera getCarrera() {
        return carrera;
    }

    public Materia getMateria() {
        return materia;
    }

    public int getSemestre() {
        return semestre;
    }
}
