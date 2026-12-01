package com.escuela.model;

import java.math.BigDecimal;

public class ResumenDashboard {

    private final long alumnos;
    private final long profesores;
    private final long grupos;
    private final long inscripciones;
    private final long pagos;
    private final BigDecimal importeRecibido;

    public ResumenDashboard(long alumnos, long profesores, long grupos, long inscripciones,
                            long pagos, BigDecimal importeRecibido) {
        this.alumnos = alumnos;
        this.profesores = profesores;
        this.grupos = grupos;
        this.inscripciones = inscripciones;
        this.pagos = pagos;
        this.importeRecibido = importeRecibido;
    }

    public long getAlumnos() {
        return alumnos;
    }

    public long getProfesores() {
        return profesores;
    }

    public long getGrupos() {
        return grupos;
    }

    public long getInscripciones() {
        return inscripciones;
    }

    public long getPagos() {
        return pagos;
    }

    public BigDecimal getImporteRecibido() {
        return importeRecibido;
    }
}
