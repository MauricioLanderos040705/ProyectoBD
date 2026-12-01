package com.escuela.model;

public class Grupo {

    private int id;
    private final Materia materia;
    private final Profesor profesor;
    private final Periodo periodo;
    private final Aula aula;
    private final int cupo;

    public Grupo(int id, Materia materia, Profesor profesor, Periodo periodo, Aula aula, int cupo) {
        this.id = id;
        this.materia = materia;
        this.profesor = profesor;
        this.periodo = periodo;
        this.aula = aula;
        this.cupo = cupo;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Materia getMateria() {
        return materia;
    }

    public Profesor getProfesor() {
        return profesor;
    }

    public Periodo getPeriodo() {
        return periodo;
    }

    public Aula getAula() {
        return aula;
    }

    public int getCupo() {
        return cupo;
    }

    @Override
    public String toString() {
        return "Grupo " + id + " - " + materia.getNombre() + " / " + periodo.getNombre();
    }
}
