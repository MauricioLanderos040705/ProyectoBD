package com.escuela.model;

import java.math.BigDecimal;

public class FilaBoleta {

    private final int grupoId;
    private final String materia;
    private final BigDecimal parcial1;
    private final BigDecimal parcial2;
    private final BigDecimal parcial3;
    private final BigDecimal parcial4;
    private final BigDecimal promedio;
    private final String estado;

    public FilaBoleta(int grupoId, String materia, BigDecimal parcial1, BigDecimal parcial2,
                      BigDecimal parcial3, BigDecimal parcial4, BigDecimal promedio, String estado) {
        this.grupoId = grupoId;
        this.materia = materia;
        this.parcial1 = parcial1;
        this.parcial2 = parcial2;
        this.parcial3 = parcial3;
        this.parcial4 = parcial4;
        this.promedio = promedio;
        this.estado = estado;
    }

    public int getGrupoId() {
        return grupoId;
    }

    public String getMateria() {
        return materia;
    }

    public BigDecimal getParcial1() {
        return parcial1;
    }

    public BigDecimal getParcial2() {
        return parcial2;
    }

    public BigDecimal getParcial3() {
        return parcial3;
    }

    public BigDecimal getParcial4() {
        return parcial4;
    }

    public BigDecimal getPromedio() {
        return promedio;
    }

    public String getEstado() {
        return estado;
    }
}
