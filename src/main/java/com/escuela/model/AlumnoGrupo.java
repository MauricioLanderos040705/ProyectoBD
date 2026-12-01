package com.escuela.model;

import java.time.LocalDate;

public class AlumnoGrupo {

    private final int inscripcionId;
    private final int alumnoId;
    private final String alumno;
    private final String correo;
    private final String carrera;
    private final LocalDate fechaInscripcion;

    public AlumnoGrupo(int inscripcionId, int alumnoId, String alumno, String correo, String carrera, LocalDate fechaInscripcion) {
        this.inscripcionId = inscripcionId;
        this.alumnoId = alumnoId;
        this.alumno = alumno;
        this.correo = correo;
        this.carrera = carrera;
        this.fechaInscripcion = fechaInscripcion;
    }

    public int getInscripcionId() {
        return inscripcionId;
    }

    public int getAlumnoId() {
        return alumnoId;
    }

    public String getAlumno() {
        return alumno;
    }

    public String getCorreo() {
        return correo;
    }

    public String getCarrera() {
        return carrera;
    }

    public LocalDate getFechaInscripcion() {
        return fechaInscripcion;
    }
}
