package com.escuela.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

public class Horario {

    private int id;
    private final Grupo grupo;
    private final int dia;
    private final LocalTime horaInicio;
    private final LocalTime horaFin;

    public Horario(int id, Grupo grupo, int dia, LocalTime horaInicio, LocalTime horaFin) {
        this.id = id;
        this.grupo = grupo;
        this.dia = dia;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Grupo getGrupo() {
        return grupo;
    }

    public int getDia() {
        return dia;
    }

    public String getNombreDia() {
        return DayOfWeek.of(dia).getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-MX"));
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }
}
