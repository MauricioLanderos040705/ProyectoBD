package com.escuela.ui;

import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

public final class EstilosTabla {

    private EstilosTabla() {
    }

    public static <T> void mostrarEstado(TableColumn<T, String> columna) {
        columna.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String estado, boolean vacio) {
                super.updateItem(estado, vacio);
                getStyleClass().removeAll("estado-aprobada", "estado-reprobada", "estado-pendiente");
                setText(vacio ? null : estado);
                if (!vacio && estado != null) {
                    String estilo = switch (estado) {
                        case "Aprobada" -> "estado-aprobada";
                        case "Reprobada" -> "estado-reprobada";
                        default -> "estado-pendiente";
                    };
                    getStyleClass().add(estilo);
                }
            }
        });
    }
}
