package com.escuela.model;

import java.util.List;

public class PortalAlumno {

    private final Alumno alumno;
    private final List<PlanEstudios> materias;
    private final List<Profesor> profesores;
    private final List<Grupo> grupos;
    private final List<Horario> horarios;
    private final List<MateriaCargada> cargadas;

    public PortalAlumno(Alumno alumno, List<PlanEstudios> materias, List<Profesor> profesores,
                        List<Grupo> grupos, List<Horario> horarios, List<MateriaCargada> cargadas) {
        this.alumno = alumno;
        this.materias = List.copyOf(materias);
        this.profesores = List.copyOf(profesores);
        this.grupos = List.copyOf(grupos);
        this.horarios = List.copyOf(horarios);
        this.cargadas = List.copyOf(cargadas);
    }

    public Alumno getAlumno() {
        return alumno;
    }

    public List<PlanEstudios> getMaterias() {
        return materias;
    }

    public List<Profesor> getProfesores() {
        return profesores;
    }

    public List<Grupo> getGrupos() {
        return grupos;
    }

    public List<Horario> getHorarios() {
        return horarios;
    }

    public List<MateriaCargada> getCargadas() {
        return cargadas;
    }
}
