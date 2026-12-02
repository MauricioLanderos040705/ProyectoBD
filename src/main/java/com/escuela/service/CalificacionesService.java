package com.escuela.service;

import java.math.BigDecimal;

public final class CalificacionesService {

    private CalificacionesService() {
    }

    public static void validar(int parcial, BigDecimal nota) {
        if (parcial < 1 || parcial > 4) {
            throw new IllegalArgumentException("El parcial debe estar entre 1 y 4.");
        }
        if (nota == null || nota.compareTo(BigDecimal.ZERO) < 0
                || nota.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("La nota debe estar entre 0 y 100.");
        }
        if (nota.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("La nota admite hasta dos decimales.");
        }
    }
}
