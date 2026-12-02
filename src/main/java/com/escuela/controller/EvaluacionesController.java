package com.escuela.controller;

import com.escuela.util.Sesion;

import javafx.fxml.FXML;
import javafx.scene.control.TabPane;

public class EvaluacionesController {

    @FXML private TabPane pestanas;
    @FXML private CalificacionesController calificacionesController;
    @FXML private AsistenciasController asistenciasController;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        calificacionesController.recargar();
        pestanas.getSelectionModel().selectedIndexProperty().addListener((propiedad, anterior, indice) -> {
            if (indice.intValue() == 0) {
                calificacionesController.recargar();
            } else if (indice.intValue() == 1) {
                asistenciasController.recargar();
            }
        });
    }
}
