package com.escuela.controller;

import com.escuela.util.Sesion;

import javafx.fxml.FXML;
import javafx.scene.control.TabPane;

public class GruposHorariosController {

    @FXML private TabPane pestanas;
    @FXML private GruposController gruposController;
    @FXML private HorariosController horariosController;

    @FXML
    private void initialize() {
        Sesion.exigirAdministrador();
        gruposController.recargar();
        pestanas.getSelectionModel().selectedIndexProperty().addListener((propiedad, anterior, indice) -> {
            if (indice.intValue() == 0) {
                gruposController.recargar();
            } else if (indice.intValue() == 1) {
                horariosController.recargar();
            }
        });
    }
}
