package com.escuela.model;

import java.math.BigDecimal;

public class FilaBoleta {

    private final int grupoId;
    private final String materia;
    private final Integer parcial;
    private final BigDecimal nota;
    private final BigDecimal promedio;

    public FilaBoleta(int grupoId, String materia, Integer parcial, BigDecimal nota, BigDecimal promedio) {
        this.grupoId = grupoId;
        this.materia = materia;
        this.parcial = parcial;
        this.nota = nota;
        this.promedio = promedio;
    }

    public int getGrupoId() {
        return grupoId;
    }

    public String getMateria() {
        return materia;
    }

    public Integer getParcial() {
        return parcial;
    }

    public BigDecimal getNota() {
        return nota;
    }

    public BigDecimal getPromedio() {
        return promedio;
    }
}
