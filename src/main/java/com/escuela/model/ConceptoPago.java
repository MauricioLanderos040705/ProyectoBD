package com.escuela.model;

import java.math.BigDecimal;

public class ConceptoPago {

    private int id;
    private final String descripcion;
    private final BigDecimal montoBase;

    public ConceptoPago(int id, String descripcion, BigDecimal montoBase) {
        this.id = id;
        this.descripcion = descripcion;
        this.montoBase = montoBase;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public BigDecimal getMontoBase() {
        return montoBase;
    }

    @Override
    public String toString() {
        return descripcion + " (#" + id + ")";
    }
}
