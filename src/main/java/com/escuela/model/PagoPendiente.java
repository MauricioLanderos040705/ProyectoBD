package com.escuela.model;

import java.math.BigDecimal;

public class PagoPendiente {

    private final int alumnoId;
    private final String alumno;
    private final int conceptoId;
    private final String concepto;
    private final BigDecimal montoBase;
    private final BigDecimal pagado;
    private final BigDecimal saldo;

    public PagoPendiente(int alumnoId, String alumno, int conceptoId, String concepto, BigDecimal montoBase, BigDecimal pagado, BigDecimal saldo) {
        this.alumnoId = alumnoId;
        this.alumno = alumno;
        this.conceptoId = conceptoId;
        this.concepto = concepto;
        this.montoBase = montoBase;
        this.pagado = pagado;
        this.saldo = saldo;
    }

    public int getAlumnoId() {
        return alumnoId;
    }

    public String getAlumno() {
        return alumno;
    }

    public int getConceptoId() {
        return conceptoId;
    }

    public String getConcepto() {
        return concepto;
    }

    public BigDecimal getMontoBase() {
        return montoBase;
    }

    public BigDecimal getPagado() {
        return pagado;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }
}
